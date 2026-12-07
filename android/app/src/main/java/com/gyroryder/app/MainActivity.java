package com.gyroryder.app;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    /** Bouton Retour d'Android : revient d'un écran en arrière dans l'app ; l'app ne se ferme que sur l'écran du compteur. */
    @Override
    public void onBackPressed() {
        if (getBridge() == null || getBridge().getWebView() == null) {
            super.onBackPressed();
            return;
        }
        getBridge().getWebView().evaluateJavascript(
                "(window.__backHandled ? window.__backHandled() : false)",
                new android.webkit.ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String value) {
                        if (!"true".equals(value)) MainActivity.super.onBackPressed();
                    }
                });
    }
}
