/**
 * John - Secure LiveKit Token Server
 * 
 * Issues short-lived JWT tokens for Android clients to join LiveKit rooms.
 * Follows security best practices: no secrets in client, minimal grants.
 */

import express from 'express';
import { AccessToken, RoomServiceClient } from 'livekit-server-sdk';
import dotenv from 'dotenv';
import crypto from 'crypto';

dotenv.config();

const app = express();
app.use(express.json());

// Environment validation
const requiredEnvVars = ['LIVEKIT_URL', 'LIVEKIT_API_KEY', 'LIVEKIT_API_SECRET'];
for (const envVar of requiredEnvVars) {
  if (!process.env[envVar]) {
    console.error(`❌ Missing required environment variable: ${envVar}`);
    process.exit(1);
  }
}

const PORT = process.env.PORT || 3000;
const LIVEKIT_URL = process.env.LIVEKIT_URL;
const LIVEKIT_API_KEY = process.env.LIVEKIT_API_KEY;
const LIVEKIT_API_SECRET = process.env.LIVEKIT_API_SECRET;

// Token TTL: 5 minutes (300 seconds) - short-lived for security
const TOKEN_TTL_SECONDS = 300;

// Room service client for room management
const roomService = new RoomServiceClient(
  LIVEKIT_URL,
  LIVEKIT_API_KEY,
  LIVEKIT_API_SECRET
);

/**
 * Health check endpoint
 */
app.get('/health', (req, res) => {
  res.json({ 
    status: 'ok', 
    service: 'john-token-server',
    timestamp: new Date().toISOString()
  });
});

/**
 * Token generation endpoint
 * 
 * POST /token
 * Body: { userId: string, roomName?: string, userName?: string }
 * 
 * Returns: { token: string, url: string, roomName: string }
 */
app.post('/token', async (req, res) => {
  try {
    const { userId, roomName, userName } = req.body;

    // Validation
    if (!userId) {
      return res.status(400).json({ 
        error: 'userId is required',
        code: 'MISSING_USER_ID'
      });
    }

    // Generate room name if not provided (one room per user for privacy)
    const finalRoomName = roomName || `john-${userId}`;
    const finalUserName = userName || `User-${userId.substring(0, 8)}`;

    // Ensure room exists (create if needed)
    try {
      await roomService.createRoom({
        name: finalRoomName,
        emptyTimeout: 600, // Auto-delete after 10 minutes of being empty
        maxParticipants: 2, // User + Agent only
      });
      console.log(`✅ Room created or already exists: ${finalRoomName}`);
    } catch (error) {
      // Room might already exist, that's fine
      if (!error.message?.includes('already exists')) {
        console.warn(`⚠️  Room creation warning: ${error.message}`);
      }
    }

    // Create access token with minimal grants
    const at = new AccessToken(
      LIVEKIT_API_KEY,
      LIVEKIT_API_SECRET,
      {
        identity: userId,
        name: finalUserName,
        ttl: TOKEN_TTL_SECONDS,
      }
    );

    // Grant permissions: join room, publish audio (mic), subscribe to tracks
    at.addGrant({
      roomJoin: true,
      room: finalRoomName,
      canPublish: true,
      canPublishData: true,
      canSubscribe: true,
      // Restrict to audio only for security
      canPublishSources: ['microphone'],
    });

    const token = await at.toJwt();

    console.log(`🎫 Token issued for user: ${userId} in room: ${finalRoomName}`);

    res.json({
      token,
      url: LIVEKIT_URL,
      roomName: finalRoomName,
      expiresIn: TOKEN_TTL_SECONDS,
      issuedAt: new Date().toISOString(),
    });

  } catch (error) {
    console.error('❌ Token generation error:', error);
    res.status(500).json({ 
      error: 'Failed to generate token',
      code: 'TOKEN_GENERATION_FAILED',
      message: error.message
    });
  }
});

/**
 * Token refresh endpoint
 * 
 * POST /token/refresh
 * Body: { userId: string, roomName: string }
 * 
 * Allows client to refresh token before expiry
 */
app.post('/token/refresh', async (req, res) => {
  try {
    const { userId, roomName } = req.body;

    if (!userId || !roomName) {
      return res.status(400).json({ 
        error: 'userId and roomName are required',
        code: 'MISSING_PARAMETERS'
      });
    }

    // Generate new token (same logic as /token)
    const at = new AccessToken(
      LIVEKIT_API_KEY,
      LIVEKIT_API_SECRET,
      {
        identity: userId,
        ttl: TOKEN_TTL_SECONDS,
      }
    );

    at.addGrant({
      roomJoin: true,
      room: roomName,
      canPublish: true,
      canPublishData: true,
      canSubscribe: true,
      canPublishSources: ['microphone'],
    });

    const token = await at.toJwt();

    console.log(`🔄 Token refreshed for user: ${userId} in room: ${roomName}`);

    res.json({
      token,
      expiresIn: TOKEN_TTL_SECONDS,
      issuedAt: new Date().toISOString(),
    });

  } catch (error) {
    console.error('❌ Token refresh error:', error);
    res.status(500).json({ 
      error: 'Failed to refresh token',
      code: 'TOKEN_REFRESH_FAILED',
      message: error.message
    });
  }
});

/**
 * List active rooms (admin/debug endpoint)
 */
app.get('/rooms', async (req, res) => {
  try {
    const rooms = await roomService.listRooms();
    res.json({ 
      rooms: rooms.map(room => ({
        name: room.name,
        numParticipants: room.numParticipants,
        creationTime: room.creationTime,
      }))
    });
  } catch (error) {
    console.error('❌ List rooms error:', error);
    res.status(500).json({ 
      error: 'Failed to list rooms',
      message: error.message
    });
  }
});

/**
 * Generate secure user ID (helper for testing)
 */
app.get('/generate-user-id', (req, res) => {
  const userId = `user-${crypto.randomBytes(16).toString('hex')}`;
  res.json({ userId });
});

// Error handling middleware
app.use((err, req, res, next) => {
  console.error('❌ Unhandled error:', err);
  res.status(500).json({ 
    error: 'Internal server error',
    code: 'INTERNAL_ERROR'
  });
});

// Start server
app.listen(PORT, () => {
  console.log(`
╔═══════════════════════════════════════════╗
║   John - LiveKit Token Server             ║
║   Running on http://localhost:${PORT}      ║
╚═══════════════════════════════════════════╝

📡 LiveKit URL: ${LIVEKIT_URL}
🔑 API Key: ${LIVEKIT_API_KEY.substring(0, 10)}...
⏱️  Token TTL: ${TOKEN_TTL_SECONDS}s

Endpoints:
  GET  /health              - Health check
  POST /token               - Generate token
  POST /token/refresh       - Refresh token
  GET  /rooms               - List active rooms
  GET  /generate-user-id    - Generate test user ID
  `);
});

export default app;
