package com.dfdx047.odinhub.remote

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dfdx047.odinhub.models.ButtonAction
import com.dfdx047.odinhub.models.TdpProfiles
import com.dfdx047.odinhub.tools.ButtonActionHandler
import com.dfdx047.odinhub.tools.hardware.PerformanceManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Point d'entrée pour une app externe (ex: Digitek Launcher) qui veut déclencher une action
 * d'Odin Hub depuis son propre quick menu, SANS ouvrir la fenêtre flottante d'Odin Hub (pas
 * navigable à la manette) : on applique directement le réglage demandé, l'UI (boutons, mise en
 * forme, focus manette) reste entièrement dessinée par l'app appelante.
 *
 * Deux familles de commandes, dans l'extra [EXTRA_ACTION] :
 *   - "tdp:<id>" où id est un des 4 profils fixes de [TdpProfiles] (power_save/balanced/
 *     triple_a/stock) -- watts appliqués via [PerformanceManager.applyTdpSelection], la même
 *     fonction que les chips de l'écran Performance.
 *   - l'id d'un [ButtonAction] (ex. "toggle_hud") -- délégué à [ButtonActionHandler.perform],
 *     déjà utilisé par les gestes du bouton Home et les macros M1/M2. "toggle_overlay" marche
 *     toujours ici mais ouvre la fenêtre flottante d'Odin Hub -- pas ce que veut un launcher qui
 *     dessine son propre menu.
 *
 * Protégé par le custom permission signature CONTROL : seule une app signée avec le même
 * certificat qu'Odin Hub peut envoyer ce broadcast (voir AndroidManifest.xml).
 */
@AndroidEntryPoint
class OdinHubControlReceiver : BroadcastReceiver() {

    @Inject lateinit var buttonActions: ButtonActionHandler
    @Inject lateinit var performanceManager: PerformanceManager

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CONTROL) return
        val command = intent.getStringExtra(EXTRA_ACTION)
        if (command != null && command.startsWith(TDP_PREFIX)) {
            applyTdp(command.removePrefix(TDP_PREFIX))
            return
        }
        val action = ButtonAction.fromId(command)
        if (action == ButtonAction.NONE) {
            Log.w(TAG, "commande inconnue: $command")
            return
        }
        runCatching { buttonActions.perform(action) }
            .onFailure { Log.w(TAG, "perform($action) a échoué", it) }
    }

    private fun applyTdp(profileId: String) {
        val profile = TdpProfiles.byId(profileId)
        if (profile == null) {
            Log.w(TAG, "profil TDP inconnu: $profileId")
            return
        }
        runCatching { performanceManager.applyTdpSelection(profile.watts) }
            .onFailure { Log.w(TAG, "applyTdpSelection(${profile.id}) a échoué", it) }
    }

    companion object {
        const val ACTION_CONTROL = "com.dfdx047.odinhub.action.CONTROL"
        const val EXTRA_ACTION = "action"
        const val PERMISSION_CONTROL = "com.dfdx047.odinhub.permission.CONTROL"
        private const val TDP_PREFIX = "tdp:"
        private const val TAG = "OdinHubControlReceiver"
    }
}
