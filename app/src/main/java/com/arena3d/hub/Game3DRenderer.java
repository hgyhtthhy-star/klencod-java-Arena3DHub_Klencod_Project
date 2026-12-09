package com.arena3d.hub;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class Game3DRenderer implements GLSurfaceView.Renderer {

    private static final String VERTEX_SHADER =
            "uniform mat4 uMVPMatrix;\n" +
            "attribute vec4 vPosition;\n" +
            "void main() {\n" +
            "  gl_Position = uMVPMatrix * vPosition;\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "uniform vec4 vColor;\n" +
            "void main() {\n" +
            "  gl_FragColor = vColor;\n" +
            "}\n";

    private final float[] vpMatrix = new float[16];
    private final float[] viewMatrix = new float[16];
    private final float[] projMatrix = new float[16];
    private final float[] modelMatrix = new float[16];
    private final float[] mvpMatrix = new float[16];

    private FloatBuffer cubeBuffer;
    private int program;
    private int positionHandle;
    private int colorHandle;
    private int mvpHandle;

    private volatile String activeMode = "ركض 3D";
    private volatile boolean isRunning = true;
    private volatile float playerLaneX = 0.0f;
    private volatile float playerY = 0.0f;
    private volatile float playerZ = 2.0f;
    private volatile int score = 0;

    private float obstacleZ = -10.0f;
    private float obstacleLaneX = 0.0f;
    private float bot1Z = 0.5f;
    private float bot1X = -1.25f;
    private float bot2Z = -1.5f;
    private float bot2X = 1.25f;
    private float animPhase = 0.0f;

    public interface GameListener {
        void onScoreUpdated(int newScore, String statusText);
    }

    private final GameListener listener;

    public Game3DRenderer(GameListener listener) {
        this.listener = listener;
        float[] vertices = {
                // Front
                -0.4f, -0.4f,  0.4f,   0.4f, -0.4f,  0.4f,   0.4f,  0.4f,  0.4f,
                -0.4f, -0.4f,  0.4f,   0.4f,  0.4f,  0.4f,  -0.4f,  0.4f,  0.4f,
                // Back
                -0.4f, -0.4f, -0.4f,  -0.4f,  0.4f, -0.4f,   0.4f,  0.4f, -0.4f,
                -0.4f, -0.4f, -0.4f,   0.4f,  0.4f, -0.4f,   0.4f, -0.4f, -0.4f,
                // Top
                -0.4f,  0.4f, -0.4f,  -0.4f,  0.4f,  0.4f,   0.4f,  0.4f,  0.4f,
                -0.4f,  0.4f, -0.4f,   0.4f,  0.4f,  0.4f,   0.4f,  0.4f, -0.4f,
                // Bottom
                -0.4f, -0.4f, -0.4f,   0.4f, -0.4f, -0.4f,   0.4f, -0.4f,  0.4f,
                -0.4f, -0.4f, -0.4f,   0.4f, -0.4f,  0.4f,  -0.4f, -0.4f,  0.4f,
                // Left
                -0.4f, -0.4f, -0.4f,  -0.4f, -0.4f,  0.4f,  -0.4f,  0.4f,  0.4f,
                -0.4f, -0.4f, -0.4f,  -0.4f,  0.4f,  0.4f,  -0.4f,  0.4f, -0.4f,
                // Right
                 0.4f, -0.4f, -0.4f,   0.4f,  0.4f, -0.4f,   0.4f,  0.4f,  0.4f,
                 0.4f, -0.4f, -0.4f,   0.4f,  0.4f,  0.4f,   0.4f, -0.4f,  0.4f
        };
        ByteBuffer bb = ByteBuffer.allocateDirect(vertices.length * 4);
        bb.order(ByteOrder.nativeOrder());
        cubeBuffer = bb.asFloatBuffer();
        cubeBuffer.put(vertices);
        cubeBuffer.position(0);
    }

    public void setMode(String mode) {
        this.activeMode = mode;
        this.isRunning = true;
        this.obstacleZ = -9.0f;
    }

    public void moveLane(int delta) {
        if (!isRunning) {
            isRunning = true;
            score = 0;
            obstacleZ = -9.0f;
        }
        playerLaneX = Math.max(-1.35f, Math.min(1.35f, playerLaneX + (delta * 1.35f)));
    }

    public void jump() {
        if (!isRunning) {
            isRunning = true;
            score = 0;
            obstacleZ = -9.0f;
        }
        if (playerY <= 0.05f) {
            playerY = 0.85f;
        }
    }

    public int getScore() {
        return score;
    }

    public String getActiveMode() {
        return activeMode;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.04f, 0.08f, 0.14f, 1.0f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);

        int vShader = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER);
        int fShader = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vShader);
        GLES20.glAttachShader(program, fShader);
        GLES20.glLinkProgram(program);

        positionHandle = GLES20.glGetAttribLocation(program, "vPosition");
        colorHandle = GLES20.glGetUniformLocation(program, "vColor");
        mvpHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float ratio = (float) width / Math.max(1, height);
        Matrix.frustumM(projMatrix, 0, -ratio, ratio, -1.0f, 1.0f, 1.5f, 25.0f);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);

        Matrix.setLookAtM(viewMatrix, 0,
                0.0f, 2.4f, 6.2f,
                0.0f, 0.2f, -2.0f,
                0.0f, 1.0f, 0.0f);
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0);

        animPhase += 0.08f;
        if (playerY > 0.0f) {
            playerY = Math.max(0.0f, playerY - 0.045f);
        }

        // Draw 3D track / arena floor slab
        drawCube(0.0f, -0.95f, -3.5f, 5.2f, 0.2f, 14.0f, 0.08f, 0.22f, 0.34f, 1.0f);

        if (isRunning) {
            float speed = "مشاركة جماعية".equals(activeMode) ? 0.14f : 0.18f;
            obstacleZ += speed;
            bot1Z = (float) Math.sin(animPhase * 0.7f) * 2.5f - 1.0f;
            bot1X = (float) Math.cos(animPhase * 0.5f) * 1.2f;
            bot2Z = (float) Math.cos(animPhase * 0.6f) * 2.5f - 1.5f;
            bot2X = (float) Math.sin(animPhase * 0.5f) * 1.2f;

            // Check collision with obstacle
            if (Math.abs(obstacleZ - playerZ) < 0.65f && Math.abs(obstacleLaneX - playerLaneX) < 0.65f && playerY < 0.45f) {
                isRunning = false;
                if (listener != null) {
                    listener.onScoreUpdated(score, "اصطدام بعائق! اضغط قفز أو يسار/يمين للبدء من جديد.");
                }
            } else if (obstacleZ > 4.5f) {
                score += 10;
                obstacleZ = -10.5f;
                int laneIdx = ((int) (Math.random() * 3)) - 1;
                obstacleLaneX = laneIdx * 1.35f;
                if (listener != null) {
                    listener.onScoreUpdated(score, "جري نشط (" + activeMode + ") - النقاط: " + score);
                }
            }
        }

        // Draw main 3D player cube (cyan/emerald)
        drawCube(playerLaneX, -0.35f + playerY, playerZ, 0.85f, 0.85f, 0.85f, 0.06f, 0.85f, 0.72f, 1.0f);

        // Draw group / virtual players in arena (amber & violet)
        drawCube(bot1X, -0.35f, bot1Z, 0.75f, 0.75f, 0.75f, 0.98f, 0.65f, 0.12f, 1.0f);
        drawCube(bot2X, -0.35f, bot2Z, 0.75f, 0.75f, 0.75f, 0.65f, 0.35f, 0.95f, 1.0f);

        // Draw 3D obstacle
        drawCube(obstacleLaneX, -0.35f, obstacleZ, 0.9f, 0.9f, 0.9f, 0.95f, 0.24f, 0.32f, 1.0f);
    }

    private void drawCube(float tx, float ty, float tz, float sx, float sy, float sz,
                            float r, float g, float b, float a) {
        Matrix.setIdentityM(modelMatrix, 0);
        Matrix.translateM(modelMatrix, 0, tx, ty, tz);
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz);
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0);

        GLES20.glEnableVertexAttribArray(positionHandle);
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, cubeBuffer);
        GLES20.glUniform4f(colorHandle, r, g, b, a);
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36);
        GLES20.glDisableVertexAttribArray(positionHandle);
    }

    private int loadShader(int type, String shaderCode) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, shaderCode);
        GLES20.glCompileShader(shader);
        return shader;
    }
}
