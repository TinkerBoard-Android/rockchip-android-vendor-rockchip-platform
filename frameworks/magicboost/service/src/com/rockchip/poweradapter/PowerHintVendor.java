package com.rockchip.poweradapter;

/**
 * Defines string constants for available performance profiles in MagicBoost.
 * These names should correspond to profiles defined in magic_boost.json.
 */
/**
 * @hide
 * */
public final class PowerHintVendor {

    // --- Generic Profiles ---
    public static final String PROFILE_BENCHMARK = "benchmark";
    public static final String PROFILE_GAME = "game";
    public static final String PROFILE_GAME_LOADING = "game_loading";
    public static final String PROFILE_APP_LAUNCH = "app_lunch"; // Note: "lunch" in config
    public static final String PROFILE_INTERACTIVE = "interactive";
    public static final String PROFILE_EXPENSIVE_RENDERING = "expensive_rendering";
    public static final String PROFILE_DEVICE_IDLE = "device_idle";
    public static final String PROFILE_DISPLAY_INACTIVE = "display_inactive";
    public static final String PROFILE_LOWEST_POWER = "lowest_power";
    public static final String PROFILE_TOUCH_BOOST = "touch_boost";

    // --- AOSP Standard Boost/Mode Mapping ---
    // Boosts
    public static final String PROFILE_BOOST_INTERACTION = "interaction";
    public static final String PROFILE_BOOST_DISPLAY_UPDATE_IMMINENT = "display_update_imminent";
    public static final String PROFILE_BOOST_ML_ACC = "ml_acc";
    public static final String PROFILE_BOOST_AUDIO_LAUNCH = "audio_launch";
    public static final String PROFILE_BOOST_CAMERA_LAUNCH = "camera_launch";
    public static final String PROFILE_BOOST_CAMERA_SHOT = "camera_shot";

    // Modes (some may overlap with generic profiles)
    public static final String PROFILE_MODE_LAUNCH = PROFILE_APP_LAUNCH;
    public static final String PROFILE_MODE_GAME = PROFILE_GAME;
    public static final String PROFILE_MODE_GAME_LOADING = PROFILE_GAME_LOADING;
    public static final String PROFILE_MODE_INTERACTIVE = PROFILE_INTERACTIVE;
    public static final String PROFILE_MODE_EXPENSIVE_RENDERING = PROFILE_EXPENSIVE_RENDERING;
    public static final String PROFILE_MODE_DEVICE_IDLE = PROFILE_DEVICE_IDLE;
    public static final String PROFILE_MODE_DISPLAY_INACTIVE = PROFILE_DISPLAY_INACTIVE;
    public static final String PROFILE_MODE_AUDIO_STREAMING_LOW_LATENCY = "audio_streaming_low_latency";
    public static final String PROFILE_MODE_CAMERA_STREAMING_SECURE = "camera_streaming_secure";
    public static final String PROFILE_MODE_CAMERA_STREAMING_LOW = "camera_streaming_low";
    public static final String PROFILE_MODE_CAMERA_STREAMING_MID = "camera_streaming_mid";
    public static final String PROFILE_MODE_CAMERA_STREAMING_HIGH = "camera_streaming_high";

    private PowerHintVendor() {}
}
