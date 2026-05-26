# **SkillMatch — Backend API**

**Curso:** CS 2031 Desarrollo Basado en Plataforma **Integrantes:**

* Gabriel Ormachea Mamani \- 202510633  
* [Omar Alonso Guzmán Harvey](mailto:omar.guzman@utec.edu.pe) \- 202510519  
* [Jose Manuel Timana Carmona](mailto:jose.timana@utec.edu.pe)\- 202510502

## **Índice**

1. [Introducción](https://www.google.com/search?q=%23introducci%C3%B3n)  
2. [Identificación del Problema o Necesidad](https://www.google.com/search?q=%23identificaci%C3%B3n-del-problema-o-necesidad)  
3. [Descripción de la Solución](https://www.google.com/search?q=%23descripci%C3%B3n-de-la-soluci%C3%B3n)  
4. [Modelo de Entidades](https://www.google.com/search?q=%23modelo-de-entidades)  
5. [Testing y Manejo de Errores](https://www.google.com/search?q=%23testing-y-manejo-de-errores)  
6. [Medidas de Seguridad Implementadas](https://www.google.com/search?q=%23medidas-de-seguridad-implementadas)  
7. [Eventos y Asincronía](https://www.google.com/search?q=%23eventos-y-asincron%C3%ADa)  
8. [GitHub & Management](https://www.google.com/search?q=%23github--management)  
9. [Conclusión](https://www.google.com/search?q=%23conclusi%C3%B3n)  
10. [Apéndices](https://www.google.com/search?q=%23ap%C3%A9ndices)

## **Introducción**

**Contexto:** Skill Match es una API REST desarrollada en Spring Boot que busca conectar a empresas con candidatos mediante evaluaciones técnicas customizadas según lo que busca una empresa. Los tests son  evaluados de manera inteligente y automatizada por Google Gemini.

**Objetivos del Proyecto:** El objetivo principal es proveer una plataforma donde las empresas puedan publicar ofertas de trabajo con pruebas personalizadas asociadas. Los estudiantes pueden aplicar a estas vacantes, resolver las pruebas técnicas y recibir un puntaje generado por IA de manera asíncrona. Finalmente, el sistema permite a las empresas filtrar todas las aplicaciones para poder conectarse con los usuarios de su elección.

## **Identificación del Problema o Necesidad**

**Descripción del Problema:** Las empresas no cuentan con sistemas eficientes y automatizados para poder seleccionar candidatos de trabajo. Esto se debe a que los CVs dependen de información autoreportada y realizar entrevistas individuales a cada uno de los postulantes es muy ineficiente y puede llegar a tener un costo económico muy alto.

**Justificación:** Nuestra API permite a las empresas implementar una capa extra para poder filtrar todos los candidatos y solamente quedarse con los que tengan características y/o habilidades deseadas.

## **Descripción de la Solución**

**Funcionalidades Implementadas:**

* **Gestión de Ofertas y Evaluaciones:** Las empresas pueden crear ofertas laborales (JobOffer) estableciendo un límite de vacantes y publicar pruebas técnicas (Assessment) con preguntas abiertas (Question).  
* **Postulaciones y Resolución:** Los usuarios (User) pueden postularse (Application) e intentar resolver las pruebas (AssessmentAttempt).  
* **Evaluación Asíncrona con IA:** Tras el envío de la prueba, el sistema procesa las respuestas del candidato interactuando con Google Gemini para generar un puntaje total y explicación del resultado. Esto es asincrónico pues dependiendo de una API externa.  
* **Notificaciones:** Las empresas pueden filtrar todas las aplicaciones de usuarios por resultados o elegir especificos, con los cuales pueden contactarse mediante correo usando JavaMail Sender.

**Tecnologías Utilizadas:**

* **Lenguaje y Framework:** Java 17, Spring Boot 3.3.  
* **Base de Datos:** PostgreSQL como base principal y H2 para pruebas  
* **Librerías Adicionales:** JJWT , ModelMapper, Lombok, JavaMailSender, Spring Web, Spring Jpa Data, Spring Security  
* **API Externa:** API de Gemini para evaluación mediante IA. Se puede cambiar el modelo en el env.

**Descripción de Entidades:**

* **User:** Posee firstName, lastName, email (único), password (hasheado con BCrypt), perfil de GitHub y un puntaje general. Es dueño de sus Applications y AssessmentAttempts.  
* **Company :** Entidad separada del usuario. Posee name, description, email (único) y password. Es dueña de los JobOffers y Assessments.  
* **JobOffer:** Representa la vacante. Contiene restricciones como vacancies (límite de cupos) y debe tener una fecha de evaluación futura.  
* **Application:** Tabla intermedia que une a User con JobOffer. Controla el estado (PENDING, ACCEPTED, REJECTED) e impide postulaciones duplicadas.  
* **Assessment y Question:** Representan el examen y sus preguntas abiertas (Tipos: CODING, SQL, LOGIC). Un Assessment requiere obligatoriamente un JobOffer previo (nullable \= false).  
* **AssessmentAttempt y Answer:** Registra el envío del estudiante. Maneja estados como PENDING\_AI\_EVALUATION, COMPLETED o AI\_EVALUATION\_FAILED. Almacena el totalScore y el globalFeedback de la IA.

## **Testing y Manejo de Errores**

**Niveles de Testing Realizados:** *Se realizaron tests de Repositorio, Unitarios y Controllers*

 

**Manejo de Errores y Excepciones:** Se implementó un @ControllerAdvice (GlobalExceptionHandler) que captura todas las excepciones y las traduce a un formato JSON uniforme con atributos timestamp, status, error y message. Se crearon excepciones personalizadas mapeadas a códigos HTTP específicos para brindar respuestas RESTful coherentes:

* ResourceNotFoundException (404).  
* EmailAlreadyExistsException / DuplicateApplicationException (409 Conflict).  
* NoVacanciesLeftException / AssessmentAlreadyCompletedException (400 Bad Request).  
* InvalidCredentialsException (401 Unauthorized).  
* ForbiddenOperationException (403 Forbidden): Utilizado estrictamente cuando un usuario intenta modificar o acceder a un recurso que no le pertenece.  
* AiEvaluationFailedException (503 Service Unavailable): Para caídas en el servicio de Gemini.

## **Medidas de Seguridad Implementadas**

**Seguridad de Datos y Arquitectura de Identidad:** User y Company tienen tablas separadas, pero la autenticación JWT usa User para verificar los correos y password. Al hacer login con un correo de una compañía, se asignará ROLE\_COMPANY. Debido a esto un usuario y una company no pueden tener el mismo correo.

**Prevención de Vulnerabilidades y Autorización:**

* **Autenticación Stateless:** En cada petición protegida, el JwtAuthenticationFilter extrae el Bearer token, verifica la firma, lee el rol y carga la entidad correcta en el SecurityContextHolder de Spring Security. Si el token está malformado, el sistema continúa sin autenticar de manera controlada.  
* **Control de Acceso (Roles):** Se utiliza @PreAuthorize a nivel de controlador para restringir rutas (ej. solo las empresas pueden acceder a POST /assessments).  
* **Fugas de Datos:** Se configuró ModelMapper para evitar sobreescrituras accidentales y se crearon Response DTOs que garantizan no filtrar información delicada al usuario..

## **Eventos y Asincronía**

La integración con Google Gemini requiere tiempos de espera considerables (dependiendo del modelo). Para no bloquear el programa, se implementó un sistema asíncrono basado en evento.

1. **Emisión del Evento:** Cuando un estudiante envía su examen (POST /attempts), el método transaccional de AttemptService persiste las respuestas con el estado PENDING\_AI\_EVALUATION, emite el evento AttemptSubmittedEvent e inmediatamente retorna un código HTTP 201 al cliente.  
2. **Procesamiento Asíncrono:** La clase AiEvaluationService recibe este evento usando @Async y @EventListener.  
3. **Llamada a la IA:** Usando un hilo secundario se envía el prompt estructurado a Gemini, se convierte el JSON que responde el modelo y finalmente actualiza la base de datos marcando el intento como COMPLETED.

## **GitHub & Management**

* **Gestión de Tareas:** Se usó github para poder dividirnos el trabajo, tratamos de dividirnos las tareas por partes que no dependen tanto entre sí (ia, tests, documentación)  
* **Control de Versiones :** Se usó git para poder controlar las versiones, se commitear después de implementar cada parte (entidades, controllers y service, ia..)

## **Conclusión**

**Logros del Proyecto:** Se logró construir un backend escalable con suficientes medidas de seguridad para que un usuario pueda usarlo sin problema. 

**Aprendizajes Clave:** La mayor dificultad vino del uso de las api externas, la ia y de el mail sender. También tuvimos algunos problemas usando transacciones pues en la mayoría de nuestros servicios requiere que modifiquemos más de una entidad a la vez.

**Trabajo Futuro:** Nuestro trabajo futuro sería implementar el uso de dewDate de los assessments que solo permitiría al usuario iniciar una prueba en una fecha que la empresa asigne. Esto no se usó por fines prácticos para esta versión. Además faltaría implementar el backend que implementaremos estas semanas para la entrega final.

## **Apéndices**

* **Postman Collection:** Ubicada en la raíz del repositorio (postman\_collection.json)


