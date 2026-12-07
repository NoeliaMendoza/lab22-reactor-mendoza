# Programación Avanzada · Laboratorio 2.2 con Project Reactor

Proyecto `lab22-reactor-mendoza` · Noelia Mendoza · Universidad de las Fuerzas Armadas ESPE, sede Santo Domingo.

[Repositorio del laboratorio](https://github.com/NoeliaMendoza/lab22-reactor-mendoza)

La demostración y la prueba de humo están verificadas. La implementación de los escenarios, seis pruebas reactivas y las evidencias de cierre siguen pendientes.

La práctica usa tres incidencias ficticias en orden fijo: `INC-001` (`ABIERTA`), `INC-002` (`EN_PROCESO`) e `INC-003` (`CERRADA`). La guía entrega los esqueletos de las clases y reserva los `TODO` para el trabajo individual.

## 1. Preparar el entorno (págs. 5–6)

En PowerShell, desde la carpeta que contiene `pom.xml`, usa el Maven de IntelliJ IDEA:

```powershell
$mvn = 'C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd'
& $mvn -v
& $mvn dependency:tree '-Dincludes=io.projectreactor'
& $mvn '-Dtest=ReactorDisponibleTest' test
```

Si Maven está en el PATH, usa `mvn` en lugar de `& $mvn`. Maven debe mostrar Java 21. El árbol debe incluir `reactor-core` y `reactor-test` en la versión 3.8.9, gestionados por el BOM 2025.0.9. La prueba de humo incluida corresponde al ejemplo de la guía.

La [verificación inicial](evidencias/fase1-maven.txt) registra las versiones, el árbol de dependencias y la ejecución de `ReactorDisponibleTest`.

## 2. Demostrar las señales (págs. 6–7)

`ec.edu.espe.pa.reactivo.Demostracion` reproduce el ejemplo y compara `doOnCancel` antes y después de `take(1)` y `take(3)`. Antes de ejecutarla, anota qué señales esperas ver primero y en qué hilo.

```powershell
& $mvn -q compile exec:java '-Dexec.mainClass=ec.edu.espe.pa.reactivo.Demostracion' |
    Tee-Object -FilePath evidencias/demostracion.txt
```

En la [corrida de referencia](evidencias/demostracion.txt), Maven ejecutó la suscripción inicial en el hilo `ec.edu.espe.pa.reactivo.Demostracion.main()`. El saludo llegó en `parallel-1`. Para el flujo de números se observaron dos datos y un error.

El paso 2.2 del PDF anticipa ausencia de cancelación con `take(3)`. Con Reactor 3.8.9 y esta fuente de tres elementos, la traza muestra `Cancelación observada en la fuente` al llegar a `C` cuando `doOnCancel` está antes de `take(3)`. El consumidor recibe `onComplete` en ambas posiciones. Compara esos dos puntos de observación en tu bitácora.

## 3. Modelar las incidencias y la traza (pág. 8)

En `ec.edu.espe.pa.reactivo.modelo` ya están `EstadoIncidencia` y el esqueleto de `Incidencia`. Completa la validación del estado y `resumen()`. Comprueba que el resumen de la segunda incidencia sea `INC-002 - EN_PROCESO` y que tanto el ID nulo como el estado nulo se rechacen.

En `ec.edu.espe.pa.reactivo.traza` ya está el esqueleto de `Traza`. Completa `registrar` y prueba dos llamadas desde un `main` temporal, con los imports de `Traza` y `Schedulers`:

```java
Traza traza = new Traza("PRUEBA", Schedulers.parallel());
traza.registrar("SUSCRIPCION", null);
traza.registrar("DATO_EMITIDO", "INC-002", "INC-002 - EN_PROCESO");
```

Comprueba que ambas líneas tengan las columnas `escenario`, `evento`, `id`, `t` e `hilo`. La primera debe mostrar `id=-`, la segunda debe añadir el detalle y el segundo tiempo debe ser igual o mayor que el primero. Copia tus resultados en la bitácora y retira el `main` temporal al cerrar la fase.

## 4. Simular la consulta (págs. 9–10)

En `ec.edu.espe.pa.reactivo.servicio` ya están `ModoSimulacion` y el esqueleto de `ServicioIncidencias`, con los tres registros y la demora de 200 ms. Completa y comprueba el servicio en este orden:

1. Implementa `buscar(id)`. Una búsqueda válida emite su incidencia. Un ID desconocido emite `NoSuchElementException`. En modo `FALLO_INC_002`, la búsqueda de `INC-002` emite `IllegalStateException` con el mensaje exacto `Consulta fallida: INC-002`.
2. Implementa `consultar(id)` como un `Mono<Incidencia>` con demora de 200 ms desde la suscripción. La llamada a `buscar(id)` va después del aviso de `Mono.delay`. Registra `INICIO_CONSULTA` al suscribirse.
3. Después de completar `Traza.registrar` de la fase 3, usa un `main` temporal. Crea el `Mono` de `INC-001` y comprueba si la traza está vacía antes de suscribirte. Luego suscríbete con callbacks de datos y error. Usa `doFinally` y un `CountDownLatch` con tiempo máximo en `main`, como en `Demostracion`.
4. Repite con `FALLO_INC_002` e `INC-002`. Guarda en la bitácora el evento de suscripción, lo que llega después de la demora y el hilo de cada señal.

## 5. Construir el flujo de resúmenes (págs. 10–11)

En `ec.edu.espe.pa.reactivo.flujo` ya está el esqueleto de `FlujoResumenes` con los IDs en el orden de la guía. Completa `resumenes()` tras verificar el servicio de la fase 4.

1. Parte de los IDs, encadena las consultas con `concatMap` y transforma cada incidencia en su línea con `map`. Devuelve el `Flux<String>` para que el consumidor se suscriba.
2. Añade las observaciones una a una. Usa esta tabla para comprobar el nombre del evento y su detalle en la traza.

| Operador | Evento | Campos que revisar |
| --- | --- | --- |
| `doOnSubscribe` | `SUSCRIPCION` | ID sin valor. |
| `doOnNext` | `DATO_EMITIDO` | ID extraído con `idDe` y línea completa como detalle. |
| `doOnComplete` | `FINALIZACION` | ID sin valor. |
| `doOnError` | `ERROR` | Tipo y mensaje de la excepción como detalle. |
| `doOnCancel` | `CANCELACION` | ID sin valor. |

3. En un `main` temporal, crea el servicio en modo `NORMAL` y suscríbete al flujo. Usa la espera con límite de `Demostracion` y anota la hora relativa de cada `INICIO_CONSULTA` y `DATO_EMITIDO`. Repite sustituyendo temporalmente `concatMap` por `flatMap`.

| Operador | Qué esperar |
| --- | --- |
| `concatMap` | Cada consulta empieza después del dato anterior. Los datos llegan aproximadamente a los 200, 400 y 600 ms, en el orden de los IDs. |
| `flatMap` | Las tres consultas se solapan. Los datos pueden llegar juntos alrededor de los 200 ms, con orden de emisión variable. |

Guarda las dos salidas en la bitácora y restaura `concatMap` al terminar. Si ambos experimentos muestran el mismo orden de IDs, compara los tiempos de inicio para comprobar si las consultas se solaparon.

## 6. Ejecutar los tres escenarios (págs. 11–13)

El esqueleto de `ec.edu.espe.pa.reactivo.App` ya conecta el servicio, el flujo, la traza y un `BaseSubscriber`. Completa los casos del `switch` y los callbacks marcados con `TODO`. En la cancelación, el consumidor debe llamar a `cancel()` tras recibir la primera línea. `hookFinally` libera la espera con límite en `main` al completar, fallar o cancelar.

| Escenario | Qué verificar |
| --- | --- |
| `EXITO` | Llegan las tres líneas en orden. Aparecen `FINALIZACION` y `CONSUMIDOR_COMPLETA`. |
| `ERROR` | Llega la primera línea. Cerca de los 400 ms aparecen `ERROR` y `CONSUMIDOR_ERROR` con el mensaje `Consulta fallida: INC-002`. La tercera consulta queda sin iniciar. |
| `CANCELACION` | Llega la primera línea y se observan `CANCELACION` y `CONSUMIDOR_CANCELA`. La segunda consulta queda sin iniciar y `FIN_OBSERVACION` cierra la ventana de control. |

Con `App` y los `TODO` de las fases 3 a 5 completados, ejecuta:

```powershell
& $mvn -q compile exec:java '-Dexec.args=EXITO' |
    Tee-Object -FilePath evidencias/traza-exito.txt
& $mvn -q compile exec:java '-Dexec.args=ERROR' |
    Tee-Object -FilePath evidencias/traza-error.txt
& $mvn -q compile exec:java '-Dexec.args=CANCELACION' |
    Tee-Object -FilePath evidencias/traza-cancelacion.txt
```

## 7. Verificar con tiempo virtual (págs. 13–15)

Ya están los dos casos modelo del PDF en `ServicioIncidenciasTest` y `FlujoResumenesTest`, junto con los esqueletos de los cuatro casos individuales. Las seis pruebas nuevas están marcadas con `@Disabled` mientras se completa la implementación. Retira la anotación de cada caso cuando esté listo y sustituye los `fail(...)` de los esqueletos por las comprobaciones de la guía.

Construye el publicador dentro del proveedor de `withVirtualTime` y conserva el límite de dos segundos en `verify`. Comprueba el orden y los intervalos, el tipo y mensaje del error, y con `PublisherProbe` que la cancelación viaja aguas arriba. Los casos modelo usan la demora esperada de 200 ms como valor fijo para que un cambio de la constante de producción pueda detectarse como regresión.

```powershell
& $mvn '-Dtest=ReactorDisponibleTest,ServicioIncidenciasTest,FlujoResumenesTest' test |
    Tee-Object -FilePath evidencias/mvn-test.txt
```

Tanto el comando con filtro como `& $mvn test` seleccionan las siete pruebas previstas por la guía. Confirma que la corrida final muestra siete pruebas, cero fallos y cero omitidas. Para el experimento de mutación, cambia temporalmente `concatMap` por `flatMap`, ejecuta la suite reactiva, guarda la evidencia de los fallos y restaura el operador original antes de la corrida final.

## 8. Preparar la entrega (págs. 16–18)

Completa la [bitácora](evidencias/bitacora.md) con tus predicciones antes de cada punto de control y tus observaciones después. Registra un commit al cerrar cada fase. Para el informe, agrega aquí el NRC, los resultados reales de las pruebas, el análisis de las trazas, las respuestas a las preguntas del PDF y tu reflexión personal. El PDF muestra NRC 32808 y la carpeta del curso dice 32821. Confirma el NRC de tu matrícula antes de anotarlo.

Prepara `LAB22_Mendoza_Noelia.zip` con `pom.xml`, `src/`, `evidencias/` y `README.md`, excluyendo `target/`. Descomprime el ZIP en otra carpeta y verifica las pruebas desde allí antes de la entrega en Moodle.

### Registro inicial de uso de IA

- **Objetivo y solicitud.** Ayuda paso a paso para preparar el proyecto y aplicar los cambios necesarios del PDF.
- **Aporte aplicado.** Configuración Maven, prueba de humo y demostración de la guía, comparación de `take(1)` y `take(3)`, transcripción de los esqueletos y casos modelo del PDF, limpieza del proyecto y organización de commits.
- **Verificación, cambio personal y limitación.** Completa estos puntos con la prueba o traza que ejecutaste, un cambio que hiciste tú y una limitación observada o una sugerencia descartada con su motivo.
