# Club Deportivo Séneca · Módulo deportivo

En Eclipse, importe la carpeta ClubDeportivo como proyecto existente y ejecute interfaz.AplicacionDeportiva con Java 17. En un club recién creado se puede entrar con admin, entrenador o socio1 y la clave demo123. Al cerrar la ventana se guardan los cambios. El archivo de datos se crea en datos/club-ejemplo.json bajo el directorio de ejecución.

## Pantallas y permisos

[Bocetos de las pantallas](Bocetos.svg)

| Usuario | Acciones |
|---|---|
| Administrador | Gestionar equipos y nóminas, competencias, rivales, fases, partidos oficiales, reportes y torneos. Registrar externos, encuentros, resultados y premios. Consultar las gráficas. |
| Entrenador | Programar entrenamientos y encuentros internos, registrar asistencia, gestionar alineaciones, resultados y estadísticas. Participar en torneos. |
| Socio | Inscribirse en academias, programar prácticas, consultar ranking, entrenamientos, historial, equipos y clasificaciones. Participar en torneos. |
| Fisioterapeuta y participante externo | Consultar torneos, inscripción, retiro y premios según las reglas del dominio. |

## Decisiones de diseño

El panel recibe la misma instancia de ClubDeportivo que usa el resto de la aplicación. Para integrar la navegación general, se puede incorporar el componente que devuelve AplicacionDeportiva.crearPanel(club, persona) después de autenticar al usuario. La ventana principal del sistema se debe encargar de guardar esa instancia.

Formulario reúne los diálogos de entrada, selección, cancelación y mensajes. PanelOperaciones y PanelTorneos conectan los botones con las operaciones existentes de los gestores. Se conservan las comprobaciones de rol, convocatoria, inscripción y estado de la competencia. La entrega de un bono utiliza GestorTorneos. El módulo de compras puede canjear ese mismo bono mediante la lógica de comercio heredada.

PanelIndicadores envía al modelo el equipo y el intervalo seleccionado. IndicadoresDeportivos calcula los valores y el lienzo los representa con Java2D. El filtro de tipo de partido afecta al pastel. Las fechas, ambas incluidas, y el equipo afectan a las dos gráficas.

El pastel cuenta partidos internos, oficiales y encuentros de torneos finalizados. En un partido interno invierte el marcador para el visitante. En un oficial, el modelo guarda los puntos propios del equipo inscrito incluso cuando juega fuera de casa. En un torneo compara los códigos de las inscripciones con la ganadora.

La línea cuenta asistencias registradas por semana, de lunes a domingo. Llegar tarde cuenta como asistir. Una semana con registros de faltas puede valer cero y una semana sin registros queda en blanco. Al programar una sesión se conserva qué convocados pertenecen a cada equipo del entrenador y de la disciplina de la instalación. Esto evita cambiar resultados históricos cuando alguien sale del equipo. Para sesiones guardadas con la versión anterior, que carecen de esa información, la consulta usa la plantilla disponible al consultar.

## Diagramas

- [Clases y relaciones del avance](Clases-general.puml)
- [Atributos, métodos y relaciones](Clases-detalle.puml)
- [Interfaz deportiva y dominio](Interfaz-deportiva.puml)

## Comprobación

IndicadoresDeportivosTest verifica el marcador desde el punto de vista del visitante, empates, exclusión de encuentros pendientes, filtros de fecha y de tipo, semanas sin registros, llegadas tarde, inasistencias, conservación del historial tras retirar un jugador y visibilidad de los indicadores según el rol. Se ejecuta junto con las pruebas del Proyecto 2 en JUnit.

Para la prueba manual, entre como entrenador, registre la asistencia de una sesión terminada y cierre la ventana. Entre como administrador, abra Indicadores deportivos y consulte las fechas de esa sesión. Verifique el equipo y la semana. Para los torneos, cree un torneo, registre las inscripciones con usuarios habilitados y consulte las posiciones después de registrar un encuentro. Al integrar comercio, compruebe el ciclo desde la entrega hasta el canje del bono.
