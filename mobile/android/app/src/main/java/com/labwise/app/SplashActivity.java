package com.labwise.app;

import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;
import android.view.TextureView;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * 启动画面：全屏静音播放 {@code res/raw/splash_video.mp4}（9:16 竖版品牌动画），
 * 播放结束后进入 {@link MainActivity}（协议页或主界面由 MainActivity 自行决定）。
 *
 * <p>比例自适应：竖屏用 {@code splash_video}（9:20）等比铺满居中裁切，横屏/平板用
 * {@code splash_video_land}（16:10）完整显示；矩阵按「先还原 TextureView 的拉伸、再统一缩放」
 * 计算，保证像素为正方形，不会出现被压扁的 Logo。</p>
 *
 * <p>播放失败、视频异常或用户点击画面时立即跳过；
 * 另设最长展示时间兜底，避免任何情况下卡在启动页。</p>
 */
public class SplashActivity extends AppCompatActivity implements TextureView.SurfaceTextureListener {

    /** 启动画面最长停留时间（视频仅 6 秒，留出解码与首帧准备余量） */
    private static final long MAX_SPLASH_MS = 9000;
    /** 最短展示时间，避免解码失败时品牌画面一闪而过 */
    private static final long MIN_SPLASH_MS = 1200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeoutTask = this::finishSplash;

    private TextureView videoView;
    private MediaPlayer player;
    private int videoWidth;
    private int videoHeight;
    /** 横屏（平板 / 横置手机）时使用独立的横版素材，并改为完整显示 */
    private boolean landscape;
    private int videoRes;

    private long startedAt;
    private boolean finished;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startedAt = System.currentTimeMillis();
        setupFullscreen();

        landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        videoRes = landscape ? R.raw.splash_video_land : R.raw.splash_video;

        FrameLayout root = new FrameLayout(this);
        // 与素材渐变接近的底色：横版在 4:3/16:9 屏上会留边，用渐变过渡避免出现硬色块
        root.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFE3E8F8, 0xFFDFE2F6, 0xFFE7E3F8}));
        root.setOnClickListener(v -> finishSplash());

        videoView = new TextureView(this);
        videoView.setOnClickListener(v -> finishSplash());
        videoView.setSurfaceTextureListener(this);
        root.addView(videoView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        handler.postDelayed(timeoutTask, MAX_SPLASH_MS);
    }

    /** 全屏沉浸：隐藏状态栏与导航栏，内容延伸到屏幕边缘 */
    private void setupFullscreen() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    /* ==================== 视频播放 ==================== */

    private void startVideo(SurfaceTexture surfaceTexture) {
        try {
            AssetFileDescriptor afd = getResources().openRawResourceFd(videoRes);
            player = new MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.setSurface(new Surface(surfaceTexture));
            player.setVolume(0f, 0f); // 启动画面静音，避免突然出声
            player.setOnVideoSizeChangedListener((mp, width, height) -> {
                videoWidth = width;
                videoHeight = height;
                applyCoverTransform();
            });
            player.setOnPreparedListener(mp -> {
                // 部分机型不会回调 onVideoSizeChanged，这里再兜底取一次尺寸
                if (videoWidth <= 0 || videoHeight <= 0) {
                    videoWidth = mp.getVideoWidth();
                    videoHeight = mp.getVideoHeight();
                }
                applyCoverTransform();
                mp.start();
            });
            player.setOnCompletionListener(mp -> finishSplash());
            player.setOnErrorListener((mp, what, extra) -> {
                finishSplash();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            finishSplash();
        }
    }

    /**
     * 计算画面缩放矩阵。
     *
     * <p>TextureView 默认会把视频缓冲直接拉伸到控件大小，所以矩阵不能只写一个等比系数，
     * 必须先把这次拉伸还原，再按统一像素尺寸缩放，否则会出现「Logo 被压扁 / 拉宽」。
     * 竖版素材按 cover（铺满裁切），横版素材按 contain（完整显示）处理。</p>
     */
    private void applyCoverTransform() {
        int vw = videoWidth;
        int vh = videoHeight;
        if ((vw <= 0 || vh <= 0) && player != null) {
            vw = player.getVideoWidth();
            vh = player.getVideoHeight();
        }
        if (videoView == null || vw <= 0 || vh <= 0) {
            return;
        }
        int viewWidth = videoView.getWidth();
        int viewHeight = videoView.getHeight();
        if (viewWidth <= 0 || viewHeight <= 0) {
            return;
        }
        float fitX = (float) viewWidth / vw;
        float fitY = (float) viewHeight / vh;
        // 每个视频像素在屏幕上的占位：cover 取较大值，contain 取较小值
        float pixel = landscape ? Math.min(fitX, fitY) : Math.max(fitX, fitY);
        float scaleX = pixel * vw / viewWidth;
        float scaleY = pixel * vh / viewHeight;
        Matrix matrix = new Matrix();
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f);
        videoView.setTransform(matrix);
    }

    private void releasePlayer() {
        if (player != null) {
            try {
                player.release();
            } catch (Exception ignored) {
                // 释放失败不影响界面退出
            }
            player = null;
        }
    }

    /* ==================== TextureView 回调 ==================== */

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
        startVideo(surface);
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
        applyCoverTransform();
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
        releasePlayer();
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture surface) {
        // 每帧回调，无需处理
    }

    /* ==================== 退出 ==================== */

    /** 结束启动画面：保证最短展示时间后跳转主界面（可重复调用） */
    private void finishSplash() {
        if (finished) {
            return;
        }
        finished = true;
        handler.removeCallbacks(timeoutTask);
        long elapsed = System.currentTimeMillis() - startedAt;
        handler.postDelayed(this::launchMain, Math.max(0, MIN_SPLASH_MS - elapsed));
    }

    private void launchMain() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(0, 0);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        super.onDestroy();
    }
}
