# Bitácora de desarrollo: Laboratorio 2.2

- Estudiante: Noelia Kassandra Mendoza Jiler
- NRC: 32821
- Proyecto: lab22-reactor-mendoza
- Fecha de inicio: 6 de diciembre de 2026

## Fase 1: preparación del proyecto

- Fecha y hora: 06/12/2026, 22:58; revisión del entorno el 07/12/2026, 10:53.
- Qué hice: creé el proyecto Maven con Java 21, la carpeta `evidencias`, el BOM de Reactor 2025.0.9, reactor-core, reactor-test, JUnit 5.11.4 y la prueba de humo `ReactorDisponibleTest`.
- Predicción: `mvn -v` mostraría Java 21 y el árbol de dependencias listaría reactor-core y reactor-test sin que yo escribiera la versión.
- Comando: `mvn -v`, `mvn dependency:tree '-Dincludes=io.projectreactor'` y `mvn test`.
- Resultado: Maven 3.9.16 con Java 21.0.12.1; reactor-core y reactor-test en la versión 3.8.9; 1 prueba aprobada y BUILD SUCCESS. Evidencia: `fase1-maven.txt`.
- Problema y solución: el comando `mvn` no estaba en el PATH de PowerShell. Lo resolví ejecutando el `mvn.cmd` que trae IntelliJ IDEA.
- Commit: `9c627b7 fase1: configurar Maven y verificar Reactor`.

## Fase 2: demostración de señales

- Fecha: 07/12/2026.
- Qué hice: escribí la clase `Demostracion` y el fragmento de `take(1)` y `take(3)`.
- Predicción: primero «Mono definido», luego onSubscribe en main, «main sigue libre», onNext 10 y 20, onError, y al final «Recibido» en un hilo parallel. Con `take(3)` esperaba que no hubiera cancelación.
- Comando: `mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion'`.
- Resultado: el orden fue el que esperaba y el valor demorado llegó en `parallel-1`. Con `take(1)`, el `doOnCancel` de arriba imprimió la cancelación y el de abajo no. Con `take(3)` también se imprimió la cancelación arriba. Evidencia: `demostracion.txt`.
- Diferencia: mi predicción de `take(3)` no se cumplió. `take(3)` cancela la fuente apenas recibe el tercer valor, antes de que `Flux.just` envíe su propio onComplete. El `doOnCancel` de abajo no se ejecutó porque hacia abajo solo llegó la finalización.
- Por qué «Mono definido» sale antes que onSubscribe: definir el Mono solo describe los pasos; la suscripción ocurre después, cuando llamo a `subscribe`.
- Commit: `5e93c44 fase2: demostrar señales y cancelación en Reactor`.

## Fase 3: modelo y traza

- Fecha: 07/12/2026.
- Qué hice: creé `EstadoIncidencia`, `Incidencia` con la validación del estado y `resumen()`, y la clase `Traza` con `CopyOnWriteArrayList` y el reloj del `Scheduler`.
- Predicción: el resumen de INC-002 sería `INC-002 - EN_PROCESO`, no se podría crear una incidencia sin estado y las dos líneas de traza tendrían las mismas columnas.
- Resultado: se cumplió. Las dos líneas de prueba fueron:
  - `escenario=PRUEBA evento=SUSCRIPCION id=- t=0ms hilo=main`
  - `escenario=PRUEBA evento=DATO_EMITIDO id=INC-002 t=22ms hilo=main detalle=INC-002 - EN_PROCESO`
- Evidencia: `fase3-modelo-traza.txt`. Eliminé el main temporal al terminar la fase.
- Corrección posterior: al revisar la guía en la Fase 8 vi que las columnas debían separarse con ` | `. Cambié `registrar` para usar `String.formatted` y volví a ejecutar las pruebas.
- Commit: `2fa737a fase3: preparar el modelo y el registro de trazas`.

## Fase 4: consulta simulada con Mono.delay

- Fecha: 07/12/2026.
- Qué hice: completé `buscar(id)` con `Mono.just` y `Mono.error`, y `consultar(id)` con `Mono.defer`, `Mono.delay` y `flatMap`.
- Por qué `buscar(id)` va dentro de `flatMap`: si lo llamo antes de `Mono.delay`, la búsqueda se haría al definir la consulta y no después de la demora. Dentro de `flatMap` se ejecuta solo cuando termina la espera.
- Predicción: sin suscripción la traza quedaría vacía; al suscribirme, INICIO_CONSULTA saldría en main y el resultado unos 200 ms después en un hilo parallel.
- Resultado: traza vacía antes de suscribirme. INICIO_CONSULTA a los 187 ms en main y resultado a los 435 ms en `parallel-1`. En modo FALLO_INC_002, el error `Consulta fallida: INC-002` llegó a los 250 ms en `parallel-2`. Evidencia: `fase4-consulta.txt`.
- Diferencia: la espera fue de unos 250 ms y no de 200 ms exactos, por el arranque de la JVM en tiempo real. En las pruebas con tiempo virtual es exactamente 200 ms.
- Commit: `16f16e2 fase4: preparar la consulta simulada de incidencias`.

## Fase 5: flujo con concatMap

- Fecha: 07/12/2026.
- Qué hice: completé `resumenes()` con `fromIterable`, `concatMap`, `map` y los cinco operadores `doOn*`.
- Predicción: con concatMap cada consulta empezaría cuando terminara la anterior; con flatMap las tres empezarían casi juntas.
- Resultado: con concatMap, INICIO_CONSULTA a los 250, 491 y 707 ms y FINALIZACION a los 922 ms. Con flatMap, las tres consultas empezaron a los 223, 240 y 241 ms, INC-002 llegó antes que INC-001 y FINALIZACION fue a los 471 ms. Evidencias: `fase5-concatmap.txt` y `fase5-flatmap.txt`.
- Commit: `d33a265 fase5: preparar el flujo ordenado de resúmenes`.

## Fase 6: escenarios con trazas

- Fecha: 07/12/2026.
- Qué hice: completé el switch de `App` y los métodos `hookOnComplete`, `hookOnError`, `hookOnCancel` y la cancelación en `hookOnNext`.
- Predicción del error: recibiría INC-001, aparecería el error de INC-002 y no habría ninguna línea de INC-003.
- Predicción de la cancelación: recibiría solo INC-001, aparecería CANCELACION, no habría INICIO_CONSULTA de INC-002 ni FINALIZACION.
- Resultado: en la primera ejecución las trazas de éxito y cancelación mostraban las tres consultas iniciadas a la vez y los datos desordenados.
- Diferencia y solución: había generado esas trazas mientras todavía tenía `flatMap` del experimento de la Fase 5. Restauré `concatMap`, ejecuté `mvn test` y volví a generar las tres trazas con `generar-evidencias.ps1`. Ahora cada consulta empieza después del dato anterior. Evidencias: `traza-exito.txt`, `traza-error.txt` y `traza-cancelacion.txt`.
- Por qué CANCELACION sale antes que CONSUMIDOR_CANCELA: `cancel()` primero avisa hacia la fuente, donde está `doOnCancel`, y después ejecuta `hookOnCancel` del consumidor.
- Commit: `d66d7a6 fase6: preparar el consumidor de escenarios`.

## Fase 7: pruebas con StepVerifier

- Fecha: 07/12/2026.
- Qué hice: completé las pruebas de error y cancelación de `FlujoResumenesTest` y las tres de `ServicioIncidenciasTest`.
- Qué comprueba cada `expectNoEvent` de la prueba de éxito: que pasen 199 ms sin ninguna señal antes de cada dato. Si INC-002 empezara antes de tiempo, llegaría a los 200 ms junto con INC-001 y la prueba fallaría.
- Resultado: 7 pruebas aprobadas, 0 fallos y BUILD SUCCESS. Evidencia: `mvn-test.txt`.
- Cambios intencionales (uno a la vez, luego restaurados):
  - Mensaje del error cambiado: fallaron `errorEnInc002SePropagaYNoSeEmiteInc003` y `consultaEnModoFalloEmiteElErrorTras200Milisegundos` con `expected: <Consulta fallida: INC-002> but was: <Consulta con error: INC-002>`.
  - Sin `doOnCancel`: falló `cancelacionTrasLaPrimeraLineaLlegaALaFuente` con `La traza debe registrar el evento CANCELACION`.
  - Demora de 100 ms: fallaron cuatro pruebas con `expected no event: onNext(...)`.
- Mutación con flatMap: predije que fallarían la prueba de éxito y la de cancelación. Fallaron tres, porque la de error también falla: con flatMap el error de INC-002 llega a los 200 ms, dentro del intervalo en que la prueba espera silencio. Evidencia: `mutacion-flatmap.txt`.
- Commit: `7be8776 fase7: añadir casos modelo y esqueletos de StepVerifier`.

## Fase 8: evidencias y entrega

- Fecha: 07/12/2026.
- Qué hice: guardé las salidas en UTF-8 en la carpeta `evidencias`, completé el README y ajusté el formato de la traza con ` | `. Comprobé que `mvn test` pasa después de todos los cambios.
- Commits: `157f34f docs: documentar las fases, evidencias y entrega` y `fase8: corregir formato de traza, evidencias y README`.
