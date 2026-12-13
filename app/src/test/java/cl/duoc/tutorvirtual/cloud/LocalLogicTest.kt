package cl.duoc.tutorvirtual.cloud

import cl.duoc.tutorvirtual.data.local.EstadoStore
import cl.duoc.tutorvirtual.data.model.EstadoEntregable
import cl.duoc.tutorvirtual.data.remote.*
import cl.duoc.tutorvirtual.data.repository.ContenidoRepository
import cl.duoc.tutorvirtual.ui.viewmodel.HitoEstadoViewModel
import cl.duoc.tutorvirtual.viewmodel.validarConsulta
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class LocalLogicTest {
    @Before fun setup(){Dispatchers.setMain(StandardTestDispatcher())}
    @After fun cleanup(){Dispatchers.resetMain()}
    @Test fun progressCannotBeSelfApproved()=runTest {
        val writes=mutableListOf<EstadoEntregable>()
        val storage=object:EstadoStore {
            override fun obtenerEstado(idHito:Int)=flowOf(EstadoEntregable.POR_INICIAR)
            override suspend fun guardarEstado(idHito:Int,estado:EstadoEntregable) {
                check(idHito==12)
                if(estado==EstadoEntregable.ENVIADO) throw java.io.IOException()
                writes.add(estado)
            }
        }
        val factory=HitoEstadoViewModel.Factory(12,storage)
        val vm=factory.create(HitoEstadoViewModel::class.java)
        advanceUntilIdle()
        vm.seleccionarEstado(EstadoEntregable.APROBADO)
        assertTrue(vm.uiState.value.mensaje.orEmpty().contains("profesor"))
        vm.seleccionarEstado(EstadoEntregable.POR_INICIAR)
        assertTrue(vm.uiState.value.mensaje.orEmpty().contains("seleccionado"))
        vm.seleccionarEstado(EstadoEntregable.EN_DESARROLLO)
        advanceUntilIdle()
        assertEquals(EstadoEntregable.EN_DESARROLLO,writes.single())
        vm.seleccionarEstado(EstadoEntregable.ENVIADO)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.guardando)
        assertEquals(EstadoEntregable.EN_DESARROLLO,vm.uiState.value.estado)
        assertTrue(vm.uiState.value.mensaje.orEmpty().contains("No se pudo"))
        vm.limpiarMensaje()
        assertNull(vm.uiState.value.mensaje)
        assertThrows(IllegalArgumentException::class.java){factory.create(EsucarViewModel::class.java)}
    }
    @Test fun contentNeverDowngradesAndSurvivesFailure()=runTest {
        var local=ContenidoRemoto(2,"original",emptyList(),emptyList())
        var server=local.copy(version=1)
        var fail=false
        val api=object:ContenidoApiService {
            override suspend fun obtenerContenido(timestamp:Long):ContenidoRemoto {
                if(fail) throw java.io.IOException()
                return server
            }
        }
        val repo=ContenidoRepository(api,{local},{local=it})
        assertEquals(2,repo.sincronizar().getOrThrow().version)
        server=local.copy(fechaActualizacion="modificada")
        assertEquals(server,repo.sincronizar().getOrThrow())
        server=server.copy(version=3)
        assertEquals(3,repo.sincronizar().getOrThrow().version)
        fail=true
        assertTrue(repo.sincronizar().isFailure)
        assertEquals(3,repo.obtenerLocal().version)
    }
    @Test fun categoryAndQuestionBounds(){
        assertNotNull(validarConsulta("Formato","a".repeat(11)))
        assertNotNull(validarConsulta("Formato","a".repeat(351)))
        assertNotNull(validarConsulta("Otra","a".repeat(12)))
        assertNull(validarConsulta("Citación","a".repeat(12)))
        assertNull(validarConsulta("Metodología","a".repeat(350)))
    }
}
