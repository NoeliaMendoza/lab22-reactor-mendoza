# Laboratorio 2.2: Flujos asíncronos con Project Reactor

| Dato | Valor |
|---|---|
| Asignatura | Programación Avanzada |
| Práctica | Laboratorio 2.2: Flujos asíncronos con Project Reactor |
| Estudiante | Noelia Kassandra Mendoza Jiler |
| NRC | 32821 |
| Docente | Ing. John Javier Cruz Garzón |
| Fecha | 7 de diciembre de 2026 |
| Repositorio | https://github.com/NoeliaMendoza/lab22-reactor-mendoza |

## Objetivo

Construir un flujo asíncrono que consulte tres incidencias simuladas en orden y verificar, mediante trazas y pruebas automatizadas, qué ocurre cuando el flujo completa, falla o se cancela.

## Requisitos

- Java 21 (Eclipse Temurin 21.0.12).
- Apache Maven 3.9 o superior (se usó Maven 3.9.16 incluido en IntelliJ IDEA).
- reactor-core y reactor-test 3.8.9, gestionados con `reactor-bom` 2025.0.9.
- JUnit Jupiter 5.11.4.
- No se necesita red para ejecutar el laboratorio, solo para descargar las dependencias la primera vez.

## Comandos

Ejecutar desde la carpeta que contiene `pom.xml`. En PowerShell, el argumento completo va entre comillas simples.

```powershell
mvn -v
mvn dependency:tree '-Dincludes=io.projectreactor'
mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion'
mvn -q compile exec:java '-Dexec.args=EXITO'
mvn -q compile exec:java '-Dexec.args=ERROR'
mvn -q compile exec:java '-Dexec.args=CANCELACION'
mvn test
```

Si `mvn` no está en el PATH, se puede usar el Maven incluido en IntelliJ IDEA:

```powershell
$mvn = 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd'
& $mvn test
```

Para regenerar todas las evidencias de una sola vez (demostración, tres trazas, `mvn test` y los cuatro cambios intencionales, que se revierten solos al terminar):

```powershell
powershell -ExecutionPolicy Bypass -File .\generar-evidencias.ps1
```

## Descripción de la solución

| Componente | Responsabilidad |
|---|---|
| `EstadoIncidencia` | Enum con los estados `ABIERTA`, `EN_PROCESO` y `CERRADA`. |
| `Incidencia` | Record que no acepta un id ni un estado nulos y produce el resumen `ID - ESTADO`, por ejemplo `INC-001 - ABIERTA`. |
| `Traza` | Registra cada evento con el formato `escenario=... \| evento=... \| id=... \| t= ... ms \| hilo=...` y un detalle opcional. Mide el tiempo con el reloj de un `Scheduler`, por lo que en las pruebas usa el tiempo virtual. Guarda las líneas en una `CopyOnWriteArrayList`, segura entre hilos. |
| `ServicioIncidencias` | `consultar(id)` devuelve `Mono<Incidencia>`. `Mono.defer` hace que el registro de `INICIO_CONSULTA` y la demora se creen al suscribirse; `Mono.delay` espera 200 ms y `flatMap` llama a `buscar(id)`. En el modo `FALLO_INC_002`, la consulta de `INC-002` termina con `IllegalStateException("Consulta fallida: INC-002")`. |
| `FlujoResumenes` | `resumenes()` parte de `Flux.fromIterable(IDS)`, usa `concatMap(servicio::consultar)` para hacer una consulta a la vez y `map` para producir cada línea. Al final están los cinco operadores `doOn*`. Devuelve el `Flux` sin suscribirse. |
| `App` | Consumidor con `BaseSubscriber`. Elige el escenario por argumento, registra lo que recibe y, en `CANCELACION`, llama a `cancel()` después de la primera línea. El hilo `main` espera con un `CountDownLatch` de 5 segundos como máximo, fuera de la canalización. |

**Cómo se simula la demora sin bloquear:** `Mono.delay` deja programado un aviso en el planificador `parallel` y libera el hilo de inmediato. No hay `Thread.sleep()`, `block()`, `blockFirst()` ni `blockLast()` dentro de la canalización. La única espera está en `App`, en el borde del programa, para que la JVM no termine antes de que lleguen las señales.

## Trazas

Las trazas están en la carpeta `evidencias`. Los tiempos varían un poco en cada ejecución.

| Escenario | Archivo | Eventos clave |
|---|---|---|
| Éxito | [traza-exito.txt](evidencias/traza-exito.txt) | `INICIO_CONSULTA` de cada incidencia aparece justo después del `DATO_EMITIDO` anterior, con unos 200 ms entre datos. Los datos llegan en orden: `INC-001`, `INC-002`, `INC-003`. Termina con `FINALIZACION` y `CONSUMIDOR_COMPLETA`. |
| Error | [traza-error.txt](evidencias/traza-error.txt) | Llega `INC-001 - ABIERTA`, empieza la consulta de `INC-002` y unos 200 ms después aparece `ERROR` con `IllegalStateException: Consulta fallida: INC-002`, seguido de `CONSUMIDOR_ERROR`. No hay ninguna línea de `INC-003` ni `FINALIZACION`. |
| Cancelación | [traza-cancelacion.txt](evidencias/traza-cancelacion.txt) | Llega `INC-001`, el consumidor cancela y aparecen `CANCELACION` y luego `CONSUMIDOR_CANCELA`. No hay `INICIO_CONSULTA` de `INC-002` ni `FINALIZACION`. `FIN_OBSERVACION` aparece unos 600 ms después sin ningún dato nuevo. |

En los tres escenarios, `SUSCRIPCION`, el primer `INICIO_CONSULTA` y `MAIN_LIBRE` salen en el hilo principal (`ec.edu.espe.pa.reactivo.App.main()`, nombre que le da el plugin exec de Maven), y los datos llegan en hilos `parallel-N`.

## Pruebas automatizadas

| Clase | Prueba | Resultado esperado | Resultado obtenido |
|---|---|---|---|
| `ReactorDisponibleTest` | `reactorYReactorTestEstanDisponibles` | `A`, `B` y `onComplete` | Aprobada |
| `ServicioIncidenciasTest` | `consultaNormalEntregaIncidenciaTras200Milisegundos` | Nada durante 199 ms; `INC-001` al llegar a 200 ms | Aprobada |
| `ServicioIncidenciasTest` | `consultaEnModoFalloEmiteElErrorTras200Milisegundos` | `IllegalStateException` con el mensaje exacto a los 200 ms | Aprobada |
| `ServicioIncidenciasTest` | `crearLaConsultaSinSuscribirseDejaLaTrazaVacia` | Traza vacía si no hay suscripción | Aprobada |
| `FlujoResumenesTest` | `exitoEmiteLasTresLineasEnOrdenYCompleta` | Tres líneas en orden, 199 ms sin eventos entre ellas, `onComplete` | Aprobada |
| `FlujoResumenesTest` | `errorEnInc002SePropagaYNoSeEmiteInc003` | `INC-001`, error con tipo y mensaje exactos, sin `INC-003` en la traza | Aprobada |
| `FlujoResumenesTest` | `cancelacionTrasLaPrimeraLineaLlegaALaFuente` | `INC-001`, cancelación confirmada con `PublisherProbe`, sin `INC-002` | Aprobada |

**Corrida final:** `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0` y `BUILD SUCCESS`.
**Evidencia:** [salida completa de Maven](evidencias/mvn-test.txt).

### Cambios intencionales

Cada cambio se hizo uno a la vez, se ejecutó `mvn test` y luego se restauró el código.

| Cambio temporal | Pruebas que fallaron | Mensaje observado | Evidencia |
|---|---|---|---|
| `flatMap` en lugar de `concatMap` | 3 de 7: `exitoEmiteLasTresLineasEnOrdenYCompleta`, `errorEnInc002SePropagaYNoSeEmiteInc003` y `cancelacionTrasLaPrimeraLineaLlegaALaFuente` | `Unexpected completion during a no-event expectation`; `Unexpected error during a no-event expectation`; `INC-002 debe quedar sin consultar después de cancelar ==> expected: <false> but was: <true>` | [mutacion-flatmap.txt](evidencias/mutacion-flatmap.txt) |
| Mensaje `Consulta con error: INC-002` | 2 de 7: `errorEnInc002SePropagaYNoSeEmiteInc003` y `consultaEnModoFalloEmiteElErrorTras200Milisegundos` | `expected: <Consulta fallida: INC-002> but was: <Consulta con error: INC-002>` | [cambio-mensaje.txt](evidencias/cambio-mensaje.txt) |
| Quitar `doOnCancel` | 1 de 7: `cancelacionTrasLaPrimeraLineaLlegaALaFuente` | `La traza debe registrar el evento CANCELACION ==> expected: <true> but was: <false>` | [cambio-sin-doOnCancel.txt](evidencias/cambio-sin-doOnCancel.txt) |
| Demora de 100 ms | 4 de 7: las dos pruebas de la consulta individual, la de éxito y la de error del flujo | `expectation failed (expected no event: onNext(...))` | [cambio-demora-100.txt](evidencias/cambio-demora-100.txt) |

Con `flatMap`, la prueba de éxito falla porque las tres líneas llegan juntas a los 200 ms y el flujo completa dentro del intervalo en que se esperaba silencio. La de cancelación falla porque la consulta de `INC-002` ya había empezado antes de cancelar. Tras restaurar el código, las 7 pruebas volvieron a pasar.

## Análisis

### 1. ¿Por qué definir un Mono o un Flux no ejecuta su código?

Un `Mono` o un `Flux` solo describe los pasos; el trabajo empieza al suscribirse. En la [demostración](evidencias/demostracion.txt), `Mono definido; todavía no hay suscripción` aparece antes que `onSubscribe`, y la prueba `crearLaConsultaSinSuscribirseDejaLaTrazaVacia` confirma que llamar a `consultar()` sin suscribirse no registra nada. `onSubscribe` y el primer `INICIO_CONSULTA` ocurren en el hilo que se suscribe (`main`). Los datos, el error y la finalización llegan en hilos `parallel-N`, porque los entrega `Mono.delay`. En las pruebas con tiempo virtual todo aparece en `main`, porque el reloj virtual ejecuta las tareas en el hilo que avanza el tiempo.

### 2. ¿Por qué concatMap conserva el orden?

`concatMap` se suscribe a una sola consulta interna a la vez y no pasa a la siguiente hasta que termina. En la Fase 5, con `concatMap` las consultas empezaron a los 250, 491 y 707 ms; con `flatMap` empezaron a los 223, 240 y 241 ms y `INC-002` llegó antes que `INC-001` ([fase5-concatmap.txt](evidencias/fase5-concatmap.txt), [fase5-flatmap.txt](evidencias/fase5-flatmap.txt)). La prueba de éxito detecta la diferencia con `expectNoEvent` de 199 ms, y la de cancelación porque con `flatMap` se registra el inicio de `INC-002`.

### 3. ¿En qué se distinguen la cancelación y la finalización normal?

La finalización viaja de la fuente al consumidor (`onComplete`) después del último dato; en la traza de éxito aparecen `FINALIZACION` y `CONSUMIDOR_COMPLETA`. La cancelación viaja del consumidor a la fuente cuando se llama a `cancel()`; en la traza aparecen `CANCELACION` y `CONSUMIDOR_CANCELA`. Después de cancelar no hay `onComplete`, porque la fuente no terminó: el consumidor dejó de pedir datos. `CANCELACION` sale antes que `CONSUMIDOR_CANCELA` porque `cancel()` primero avisa hacia arriba, donde está `doOnCancel`, y después ejecuta `hookOnCancel`.

### 4. ¿Qué indican los tiempos y los hilos?

Los tiempos muestran unos 200 ms por consulta y que, con `concatMap`, las consultas se suman una tras otra (unos 600 ms en total). El nombre del hilo indica dónde se registró cada evento, pero no prueba que nadie esperó bloqueado: un hilo podría cambiar y aun así dormir con `Thread.sleep()`. La evidencia de que la espera no bloquea es que el código usa `Mono.delay` y no tiene llamadas bloqueantes en la canalización, que `MAIN_LIBRE` aparece antes del primer dato y que las pruebas con tiempo virtual verifican 600 ms de demoras en milisegundos.

## Respuestas a las preguntas de evaluación

1. **Mono y Flux.** `Mono` emite como máximo un valor; `Flux`, una secuencia. Cada consulta busca una sola incidencia, por eso devuelve `Mono<Incidencia>`; el resumen entrega tres líneas, por eso devuelve `Flux<String>`.
2. **Mono.delay frente a Thread.sleep().** `Mono.delay` programa un aviso y libera el hilo; `Thread.sleep()` detiene el hilo hasta que pasa el tiempo. Dentro de la canalización dejaría ocupados los hilos `parallel-N`, que son pocos, y otras tareas tendrían que esperar.
3. **Por qué no se emite INC-003 en el error.** `onError` termina todo el flujo y `concatMap` ya no se suscribe a la consulta de `INC-003`. Con `onErrorResume` dentro de `concatMap`, aplicado solo a la consulta de `INC-002`, el error se cambiaría por un valor y el flujo seguiría con `INC-003`; después de `concatMap`, el flujo original ya habría terminado y solo se pasaría a otro publicador.
4. **Ubicación de doOnCancel.** La cancelación viaja hacia la fuente y solo la ven los operadores que están por encima del punto que corta la demanda. En la demostración, el `doOnCancel` colocado después de `take(1)` no se ejecutó, porque hacia abajo solo llega `onComplete`.
5. **Tiempo virtual.** Permite avanzar el reloj sin esperar, así que las pruebas son rápidas y deterministas. El flujo debe crearse dentro del proveedor porque `Mono.delay` toma el planificador al crearse; si se creara antes usaría el reloj real.
6. **PublisherProbe.** `thenCancel()` solo indica que el verificador pidió cancelar; `assertWasCancelled()` confirma que la cancelación llegó a la fuente envuelta por la sonda.

## Bitácora resumida

La bitácora completa está en [evidencias/bitacora.md](evidencias/bitacora.md).

| Punto de control | Predicción | Resultado observado |
|---|---|---|
| Demostración | Esperaba que con `take(3)` no se registrara ninguna cancelación. | Con `take(3)` también apareció `Cancelacion observada en la fuente`, porque `take` cancela al recibir el tercer valor, antes del `onComplete` de la fuente. |
| Consulta individual | Esperaba la traza vacía antes de suscribirme y el resultado unos 200 ms después, en un hilo `parallel`. | Traza vacía antes de suscribirme; `INICIO_CONSULTA` en `main` y el resultado unos 250 ms después en `parallel-1`. |
| Comparación de operadores | Esperaba que `flatMap` iniciara las tres consultas casi juntas. | Con `flatMap` las tres empezaron en menos de 20 ms y el orden de llegada cambió. |
| Escenarios | Esperaba ver las trazas con las consultas una por una. | Las primeras trazas de éxito y cancelación se guardaron mientras todavía estaba el cambio a `flatMap`; las volví a generar con `concatMap`. |
| Pruebas y cambios | Esperaba que fallaran las pruebas de éxito y cancelación con `flatMap`. | Fallaron tres: también la de error, porque `INC-002` falla a los 200 ms, antes del intervalo de silencio que espera la prueba. |

## Reflexión personal

Lo que más me costó fue entender que un `Flux` no hace nada hasta que alguien se suscribe y que cada `doOn*` solo ve lo que pasa en su lugar de la cadena. El error que más me enseñó fue haber guardado las trazas de éxito y cancelación cuando todavía tenía `flatMap` del experimento de la Fase 5: al revisarlas vi que las tres consultas empezaban juntas y que los datos llegaban desordenados, y eso me ayudó a entender en la práctica por qué `concatMap` es el operador correcto. La próxima vez restauraría el código y ejecutaría `mvn test` antes de generar cualquier evidencia, y haría el commit de cada fase en el momento.

## Conclusiones

- `Mono.defer` y `Mono.delay` permitieron que la demora de 200 ms empiece al suscribirse sin bloquear ningún hilo.
- `concatMap` garantizó que cada consulta empiece cuando termina la anterior; `flatMap` inició las tres a la vez y cambió el orden.
- El error de `INC-002` detiene el flujo antes de consultar `INC-003`, y la cancelación lo detiene antes de consultar `INC-002`, sin `onComplete`.
- Las 7 pruebas con `StepVerifier` y tiempo virtual pasaron, y cada cambio intencional hizo fallar al menos una prueba.

## Recomendaciones

- Devolver el `Flux` o el `Mono` sin suscribirse y dejar la suscripción al consumidor.
- Restaurar el código y ejecutar `mvn test` antes de guardar evidencias.
- Usar tiempo virtual y un tiempo máximo en todas las pruebas asíncronas.

## Registro de uso de inteligencia artificial

| Campo | Detalle |
|---|---|
| Herramienta | ChatGPT (OpenAI). |
| Objetivo | Entender los conceptos de la guía (Mono, Flux, evaluación perezosa, `concatMap`, tiempo virtual) y mejorar la redacción del informe y del README. |
| Prompt relevante | «¿Por qué con take(3) mi doOnCancel sí imprime la cancelación si la guía dice que no?» y «¿Cómo ejecuto Maven si mvn no está en el PATH de PowerShell?». |
| Sugerencia aplicada | Ejecutar Maven con la ruta de `mvn.cmd` de IntelliJ IDEA y usar `Mono.defer` para registrar `INICIO_CONSULTA` al suscribirse. |
| Cómo la verifiqué | Con la prueba `crearLaConsultaSinSuscribirseDejaLaTrazaVacia`, que confirma que la traza sigue vacía sin suscripción, y con la corrida de `mvn test` (7 pruebas aprobadas). |
| Cambio propio | Validé el id nulo antes de consultar el mapa y escribí las pruebas de error y cancelación con mensajes propios en los `assert`. |
| Limitación o sugerencia descartada | Se descartó capturar el error con `onErrorResume` después de `concatMap`, porque el escenario de error debe terminar con `onError` y la prueba lo verifica. |
