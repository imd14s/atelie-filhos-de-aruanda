# 🔴 Relatório de Erros — Dev Startup

> Gerado automaticamente pelo `start-dev.sh`.
> Verifique os logs completos em `.dev-logs/`.

**Gerado em:** 2026-03-09 16:58:20

## ❌ Backend (API)

```
2026-03-09 16:57:29.026 [restartedMain] ERROR o.s.b.w.e.tomcat.TomcatStarter - Error starting Tomcat context. Exception: org.springframework.beans.factory.UnsatisfiedDependencyException. Message: Error creating bean with name 'jwtAuthenticationFilter' defined in file [/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/target/classes/com/atelie/ecommerce/infrastructure/security/JwtAuthenticationFilter.class]: Unsatisfied dependency expressed through constructor parameter 0: Error creating bean with name 'tokenProvider': Injection of autowired dependencies failed
2026-03-09 16:57:29.108 [restartedMain] ERROR o.s.boot.SpringApplication - Application run failed
Caused by: org.springframework.boot.web.server.WebServerException: Unable to start embedded Tomcat
Caused by: org.springframework.beans.factory.UnsatisfiedDependencyException: Error creating bean with name 'jwtAuthenticationFilter' defined in file [/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/target/classes/com/atelie/ecommerce/infrastructure/security/JwtAuthenticationFilter.class]: Unsatisfied dependency expressed through constructor parameter 0: Error creating bean with name 'tokenProvider': Injection of autowired dependencies failed
Caused by: org.springframework.beans.factory.BeanCreationException: Error creating bean with name 'tokenProvider': Injection of autowired dependencies failed
Caused by: java.lang.IllegalArgumentException: Could not resolve placeholder 'JWT_SECRET' in value "${JWT_SECRET}"
```

**Possíveis causas:**
- 🔑 **Variável de ambiente ausente.** Verifique o `.env`.
  - Variável: `jwtAuthenticationFilter`

