import {
  Room,
  RoomEvent,
  Track,
} from "https://cdn.jsdelivr.net/npm/livekit-client@2.15.7/dist/livekit-client.esm.mjs";

const joinForm = document.getElementById("join-form");
const identityInput = document.getElementById("identity");
const roomInput = document.getElementById("room");
const nameInput = document.getElementById("name");
const joinBtn = document.getElementById("join-btn");
const leaveBtn = document.getElementById("leave-btn");
const statusEl = document.getElementById("status");
const localRoot = document.getElementById("local-participant");
const remoteRoot = document.getElementById("remote-participants");
const audioSink = document.getElementById("audio-sink");

let room = null;
const participantTiles = new Map();
const attachedTracks = new Map();

function setStatus(message, isError = false) {
  statusEl.textContent = message;
  statusEl.classList.toggle("error", isError);
}

function setConnectedState(connected) {
  identityInput.disabled = connected;
  roomInput.disabled = connected;
  nameInput.disabled = connected;
  joinBtn.disabled = connected;
  leaveBtn.disabled = !connected;
  joinBtn.textContent = "Join Room";
}

function setConnectingState(connecting) {
  joinBtn.disabled = connecting || Boolean(room);
  joinBtn.textContent = connecting ? "Joining..." : "Join Room";
}

function getParticipantId(participant) {
  return participant.sid || participant.identity;
}

function ensureParticipantTile(participant, isLocal) {
  const participantId = getParticipantId(participant);
  const root = isLocal ? localRoot : remoteRoot;
  let tile = participantTiles.get(participantId);

  if (!tile) {
    tile = document.createElement("article");
    tile.className = "participant";

    const title = document.createElement("h3");
    title.textContent = isLocal
      ? `${participant.identity} (you)`
      : participant.identity;

    const media = document.createElement("div");
    media.className = "participant-media";

    tile.append(title, media);
    root.appendChild(tile);
    participantTiles.set(participantId, tile);
  }

  return tile.querySelector(".participant-media");
}

function attachTrack(track, participant, isLocal) {
  if (!track) {
    return;
  }

  const participantId = getParticipantId(participant);
  const key = `${participantId}:${track.sid}`;

  if (attachedTracks.has(key)) {
    return;
  }

  const mediaRoot = ensureParticipantTile(participant, isLocal);
  const element = track.attach();
  element.autoplay = true;
  element.playsInline = true;

  if (track.kind === Track.Kind.Audio) {
    audioSink.appendChild(element);
  } else {
    mediaRoot.appendChild(element);
  }

  attachedTracks.set(key, {
    element,
    track,
    participantId,
  });
}

function detachTrack(track, participant) {
  if (!track) {
    return;
  }

  const participantId = getParticipantId(participant);
  const key = `${participantId}:${track.sid}`;
  const item = attachedTracks.get(key);

  if (!item) {
    return;
  }

  track.detach(item.element);
  item.element.remove();
  attachedTracks.delete(key);

  if (participantId !== getParticipantId(room?.localParticipant || {})) {
    const tile = participantTiles.get(participantId);
    const hasMedia = tile?.querySelector("video, audio");
    if (tile && !hasMedia) {
      tile.remove();
      participantTiles.delete(participantId);
    }
  }
}

function removeParticipant(participant) {
  const participantId = getParticipantId(participant);

  for (const [key, item] of attachedTracks.entries()) {
    if (item.participantId === participantId) {
      item.track.detach(item.element);
      item.element.remove();
      attachedTracks.delete(key);
    }
  }

  const tile = participantTiles.get(participantId);
  if (tile) {
    tile.remove();
    participantTiles.delete(participantId);
  }
}

function resetUi() {
  for (const item of attachedTracks.values()) {
    item.track.detach(item.element);
    item.element.remove();
  }

  attachedTracks.clear();

  for (const tile of participantTiles.values()) {
    tile.remove();
  }

  participantTiles.clear();
  localRoot.innerHTML = "";
  remoteRoot.innerHTML = "";
  audioSink.innerHTML = "";
}

function bindRoomEvents(activeRoom) {
  activeRoom.on(RoomEvent.TrackSubscribed, (track, _pub, participant) => {
    attachTrack(track, participant, false);
  });

  activeRoom.on(RoomEvent.TrackUnsubscribed, (track, _pub, participant) => {
    detachTrack(track, participant);
  });

  activeRoom.on(RoomEvent.LocalTrackPublished, (publication, participant) => {
    attachTrack(publication.track, participant, true);
  });

  activeRoom.on(RoomEvent.LocalTrackUnpublished, (publication, participant) => {
    detachTrack(publication.track, participant);
  });

  activeRoom.on(RoomEvent.ParticipantDisconnected, (participant) => {
    removeParticipant(participant);
  });

  activeRoom.on(RoomEvent.Disconnected, () => {
    resetUi();
    room = null;
    setConnectedState(false);
    setStatus("Disconnected.");
  });
}

async function joinRoom(event) {
  event.preventDefault();
  if (room) {
    return;
  }

  const identity = identityInput.value.trim();
  const roomName = roomInput.value.trim();
  const name = nameInput.value.trim() || identity;

  if (!identity || !roomName) {
    setStatus("Identity and room are required.", true);
    return;
  }

  setStatus("Requesting token...");
  setConnectingState(true);

  try {
    const response = await fetch("/token", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ identity, room: roomName, name }),
    });

    const payload = await response.json();
    if (!response.ok) {
      throw new Error(payload.error || "Token request failed.");
    }

    const activeRoom = new Room({
      adaptiveStream: true,
      dynacast: true,
    });

    bindRoomEvents(activeRoom);
    room = activeRoom;

    setStatus("Connecting to LiveKit...");
    await activeRoom.connect(payload.wsUrl, payload.token);

    await activeRoom.localParticipant.enableCameraAndMicrophone();

    activeRoom.localParticipant.trackPublications.forEach((publication) => {
      if (publication.track) {
        attachTrack(publication.track, activeRoom.localParticipant, true);
      }
    });

    activeRoom.remoteParticipants.forEach((participant) => {
      participant.trackPublications.forEach((publication) => {
        if (publication.track) {
          attachTrack(publication.track, participant, false);
        }
      });
    });

    setConnectedState(true);
    setStatus(`Connected to "${roomName}" as ${identity}.`);
  } catch (error) {
    if (room) {
      room.disconnect();
      room = null;
    }
    resetUi();
    setConnectedState(false);
    setStatus(error.message || "Connection failed.", true);
  } finally {
    setConnectingState(false);
  }
}

function leaveRoom() {
  if (!room) {
    return;
  }

  room.disconnect();
}

joinForm.addEventListener("submit", joinRoom);
leaveBtn.addEventListener("click", leaveRoom);
