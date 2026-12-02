package com.rgbintegral.vibecli.exec

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.termux.shared.termux.TermuxConstants
import java.util.concurrent.ConcurrentHashMap

private typealias TermuxService = TermuxConstants.TERMUX_APP.TERMUX_SERVICE

/**
 * Receptor declarado en el manifiesto que recibe el resultado de un comando
 * ejecutado en Termux.
 *
 * Cómo funciona: [TermuxExecutor] crea un [android.app.PendingIntent] de
 * difusión con un intent explícito dirigido a esta clase y se lo entrega a
 * Termux como [TermuxConstants.TERMUX_APP.RUN_COMMAND_SERVICE.EXTRA_PENDING_INTENT].
 * Cuando el comando termina, Termux dispara ese PendingIntent con un intent
 * que lleva el paquete de resultados en el extra
 * [TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE]. Este receptor extrae ese
 * paquete y se lo entrega a la continuación registrada para el código de
 * solicitud correspondiente.
 *
 * Supuesto documentado sobre los extras: cuando Termux dispara el
 * PendingIntent, los extras del intent que entrega se combinan con los
 * extras del intent base del PendingIntent (los del intent base se
 * conservan salvo que el intent entregado traiga la misma clave). Por eso
 * el extra [EXTRA_REQUEST_CODE], puesto por [TermuxExecutor] en el intent
 * base, sigue presente cuando llega aquí, y permite saber a qué ejecución
 * pertenece el resultado. Si Termux cambiara ese comportamiento y el código
 * no llegara, [onReceive] no encontraría ninguna continuación registrada y
 * no haría nada; la ejecución en espera terminaría por tiempo agotado.
 */
class TermuxResultReceiver : BroadcastReceiver() {

    companion object {
        /** Acción del intent de resultado que dispara Termux. */
        const val ACTION_TERMUX_RESULT = "com.rgbintegral.vibecli.ACTION_TERMUX_RESULT"

        /** Extra del intent base con el código de solicitud de la ejecución. */
        const val EXTRA_REQUEST_CODE = "request_code"

        /**
         * Continuaciones pendientes, una por ejecución en curso, con el
         * código de solicitud como clave. Mapa seguro para hilos porque
         * [onReceive] se ejecuta en el hilo principal mientras
         * [TermuxExecutor] registra y elimina desde corutinas.
         */
        private val pending = ConcurrentHashMap<Int, (Bundle?) -> Unit>()

        /** Registra la continuación que recibirá el resultado de una ejecución. */
        fun register(requestCode: Int, callback: (Bundle?) -> Unit) {
            pending[requestCode] = callback
        }

        /** Elimina la continuación de una ejecución (entregada o cancelada). */
        fun unregister(requestCode: Int) {
            pending.remove(requestCode)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val requestCode = intent.getIntExtra(EXTRA_REQUEST_CODE, -1)
        if (requestCode == -1) return
        val callback = pending.remove(requestCode) ?: return
        val resultBundle = intent.getBundleExtra(TermuxService.EXTRA_PLUGIN_RESULT_BUNDLE)
        callback(resultBundle)
    }
}
