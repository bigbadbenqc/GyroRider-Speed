package com.gyroryder.app;

import android.os.Bundle;
import android.webkit.ValueCallback;

import androidx.activity.OnBackPressedCallback;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    /**
     * Bouton Retour d'Android : la page revient d'un écran en arrière (sous-page -> Réglages -> compteur).
     * L'app ne se ferme que lorsque la page est sur le compteur.
     * Ce callback est ajouté après celui de Capacitor, donc il est appelé en premier.
     */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                final OnBackPressedCallback self = this;
                final MainActivity activity = MainActivity.this;
                if (activity.getBridge() == null || activity.getBridge().getWebView() == null) {
                    self.setEnabled(false);
                    activity.getOnBackPressedDispatcher().onBackPressed();
                    self.setEnabled(true);
                    return;
                }
                activity.getBridge().getWebView().evaluateJavascript(
                        "(window.__backHandled ? window.__backHandled() : false)",
                        new ValueCallback<String>() {
                            @Override
                            public void onReceiveValue(String value) {
                                if ("true".equals(value)) return;
                                self.setEnabled(false);
                                activity.getOnBackPressedDispatcher().onBackPressed();
                                self.setEnabled(true);
                            }
                        });
            }
        });
    }
}
