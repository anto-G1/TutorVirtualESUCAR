package cl.duoc.tutorvirtual.cloud

internal enum class Portal(val heading: String, val routes: List<Int>) {
    STUDENT("Portal del estudiante", listOf(0, 1, 2, 3, 4)),
    TEACHER("Portal del profesor guía", STUDENT.routes),
    COORDINATOR("Coordinación", listOf(5, 6, 3, 2, 4)),
    ADMIN("Administración", COORDINATOR.routes),
    UNKNOWN("Perfil", listOf(4));

    fun route(index: Int) = routes.getOrElse(index) { routes.first() }

    companion object {
        fun forRole(role: String) = entries.firstOrNull { it.name == role } ?: UNKNOWN
    }
}
