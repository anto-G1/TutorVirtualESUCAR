
package cl.duoc.tutorvirtual.data.repository

import android.content.Context
import cl.duoc.tutorvirtual.data.local.ContenidoLocalDataSource
import cl.duoc.tutorvirtual.data.remote.ContenidoRemoto
import cl.duoc.tutorvirtual.data.remote.ContenidoApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContenidoRepository internal constructor(
    private val api: ContenidoApiService,
    private val read: ()->ContenidoRemoto,
    private val write: (ContenidoRemoto)->Unit
) {
    constructor(context:Context,api:ContenidoApiService):this(api,
        {ContenidoLocalDataSource.obtenerContenido(context)},
        {ContenidoLocalDataSource.guardarContenido(context,it)})
    suspend fun sincronizar(): Result<ContenidoRemoto> =
        withContext(Dispatchers.IO) {
            try {
                val remoto = api.obtenerContenido(System.currentTimeMillis())
                val local = read()


                if (
                    remoto.version > local.version ||
                    (remoto.version == local.version && remoto != local)
                ) {
                    write(remoto)
                }


                Result.success(
                    read()
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun obtenerLocal(): ContenidoRemoto =
        withContext(Dispatchers.IO) {
            read()
        }
}
