package com.dfdx047.odinhub.remote

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dfdx047.odinhub.models.ButtonAction
import com.dfdx047.odinhub.tools.ButtonActionHandler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Point d'entrée pour une app externe (ex: Digitek Launcher) qui veut déclencher une action
 * d'Odin Hub depuis son propre quick menu, sans dupliquer la logique de [ButtonActionHandler]
 * (déjà utilisée par les gestes du bouton Home et les macros M1/M2) : on lui passe juste l'id
 * d'un [ButtonAction] (ex. "toggle_overlay", "toggle_hud").
 *
 * Protégé par le custom permission signature CONTROL : seule une app signée avec le même
 * certificat qu'Odin Hub peut envoyer ce broadcast (voir AndroidManifest.xml).
 */
@AndroidEntryPoint
class OdinHubControlReceiver : BroadcastReceiver() {

    @Inject lateinit var buttonActions: ButtonActionHandler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CONTROL) return
        val id = intent.getStringExtra(EXTRA_ACTION)
        val action = ButtonAction.fromId(id)
        if (action == ButtonAction.NONE) {
            Log.w(TAG, "commande inconnue: $id")
            return
        }
        runCatching { buttonActions.perform(action) }
            .onFailure { Log.w(TAG, "perform($action) a échoué", it) }
    }

    companion object {
        const val ACTION_CONTROL = "com.dfdx047.odinhub.action.CONTROL"
        const val EXTRA_ACTION = "action"
        const val PERMISSION_CONTROL = "com.dfdx047.odinhub.permission.CONTROL"
        private const val TAG = "OdinHubControlReceiver"
    }
}
