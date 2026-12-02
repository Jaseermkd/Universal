
package com.universal.combo;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.util.Log;

import com.unity3d.ads.*;

public class MainActivity extends Activity {

    private static final String TAG = "UniversalAds";

    private static final String GAME_ID = "800484296";
    private static final boolean TEST_MODE = true;

    private static final String BANNER_ID = "BP_Banner_Android";
    private static final String INTERSTITIAL_ID = "BP_Interstitial_Android";
    private static final String REWARDED_ID = "BP_Rewarded_Android";

    private WebView webView;
    private FrameLayout rootLayout;
    private FrameLayout bannerContainer;

    private InterstitialAd interstitialAd;
    private RewardedAd rewardedAd;
    private BannerAd bannerAd;

    private boolean adsInitialized = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        rootLayout = new FrameLayout(this);

        webView = new WebView(this);

        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient());

        webView.addJavascriptInterface(
                new AndroidAdsBridge(),
                "AndroidAds"
        );

        rootLayout.addView(webView);

        bannerContainer = new FrameLayout(this);

        FrameLayout.LayoutParams bannerParams =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50),
                        android.view.Gravity.BOTTOM
                );

        bannerContainer.setLayoutParams(bannerParams);
        rootLayout.addView(bannerContainer);

        setContentView(rootLayout);

        webView.loadUrl("file:///android_asset/index.html");

        initializeUnityAds();
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    private void initializeUnityAds() {

        InitializationConfiguration config =
                new InitializationConfiguration.Builder(GAME_ID)
                        .withContext(this)
                        .withTestMode(TEST_MODE)
                        .build();

        UnityAds.initialize(config, error -> {

            if (error == null) {

                adsInitialized = true;

                Log.d(TAG, "Unity Ads Initialized");

                loadBannerAd();
                loadInterstitialAd();
                loadRewardedAd();

            } else {

                Log.e(TAG, "Initialization Error: "
                        + error.getMessage());
            }
        });
    }

    private void loadBannerAd() {

        BannerSize size = new BannerSize(
                dp(320),
                dp(50)
        );

        BannerLoadConfiguration config =
                new BannerLoadConfiguration.Builder(
                        BANNER_ID,
                        size
                ).build();

        BannerAd.load(config, (ad, error) -> {

            if (ad != null) {

                bannerAd = ad;

                runOnUiThread(() -> {

                    View adView = bannerAd.getView();

                    if (adView != null) {

                        bannerContainer.removeAllViews();

                        bannerContainer.addView(
                                adView,
                                new FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        dp(50)
                                )
                        );

                        webView.evaluateJavascript(
                                "document.getElementById('bannerPlaceholder').style.display='none';",
                                null
                        );
                    }
                });

            } else {

                Log.e(TAG, "Banner Load Error");
            }
        });
    }

    private void loadInterstitialAd() {

        LoadConfiguration config =
                new LoadConfiguration.Builder(
                        INTERSTITIAL_ID
                ).build();

        InterstitialAd.load(config, (ad, error) -> {

            if (ad != null) {

                interstitialAd = ad;

                Log.d(TAG, "Interstitial Loaded");

            } else {

                Log.e(TAG, "Interstitial Load Failed");
            }
        });
    }

    private void loadRewardedAd() {

        LoadConfiguration config =
                new LoadConfiguration.Builder(
                        REWARDED_ID
                ).build();

        RewardedAd.load(config, (ad, error) -> {

            if (ad != null) {

                rewardedAd = ad;

                Log.d(TAG, "Rewarded Ad Loaded");

            } else {

                Log.e(TAG, "Rewarded Load Failed");
            }
        });
    }

    private class AndroidAdsBridge {

        @JavascriptInterface
        public void showInterstitial(String placementId) {

            runOnUiThread(() -> {

                if (!adsInitialized ||
                        !INTERSTITIAL_ID.equals(placementId) ||
                        interstitialAd == null) {
                    return;
                }

                InterstitialAd currentAd = interstitialAd;
                interstitialAd = null;

                currentAd.show(
                        new ShowConfiguration.Builder().build(),
                        new InterstitialShowListener() {

                            @Override
                            public void onStarted(InterstitialAd ad) {}

                            @Override
                            public void onClicked(InterstitialAd ad) {}

                            @Override
                            public void onCompleted(
                                    InterstitialAd ad,
                                    ShowFinishState state) {

                                loadInterstitialAd();
                            }

                            @Override
                            public void onFailed(
                                    InterstitialAd ad,
                                    UnityAdsError error) {

                                Log.e(TAG, "Interstitial Show Failed");
                                loadInterstitialAd();
                            }
                        }
                );
            });
        }

        @JavascriptInterface
        public void showRewarded(String placementId) {

            runOnUiThread(() -> {

                if (!adsInitialized ||
                        !REWARDED_ID.equals(placementId) ||
                        rewardedAd == null) {

                    notifyRewardFailed();
                    return;
                }

                RewardedAd currentAd = rewardedAd;
                rewardedAd = null;

                currentAd.show(
                        new ShowConfiguration.Builder().build(),
                        new RewardedShowListener() {

                            @Override
                            public void onStarted(RewardedAd ad) {}

                            @Override
                            public void onClicked(RewardedAd ad) {}

                            @Override
                            public void onRewarded(RewardedAd ad) {

                                webView.evaluateJavascript(
                                        "window.onUnityRewarded && window.onUnityRewarded();",
                                        null
                                );
                            }

                            @Override
                            public void onCompleted(
                                    RewardedAd ad,
                                    ShowFinishState state) {

                                loadRewardedAd();
                            }

                            @Override
                            public void onFailed(
                                    RewardedAd ad,
                                    UnityAdsError error) {

                                notifyRewardFailed();
                                loadRewardedAd();
                            }
                        }
                );
            });
        }
    }

    private void notifyRewardFailed() {

        webView.evaluateJavascript(
                "window.onUnityRewardFailed && window.onUnityRewardFailed();",
                null
        );
    }

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {

        if (webView != null) {
            webView.destroy();
        }

        super.onDestroy();
    }
}
