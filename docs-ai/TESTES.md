## Tests e regras

# Backend

1 - Test promoção de usuario
    Apenas usuarios com role ADMIN podem promover usuarios, usuarios com role EMPLOYEE não podem promover usuarios e so podem se logar no projeto Dashboard-admin e não podem acessar o projeto frontend. usuarios CUSTOMER nunca poderam se tornar ADMIN ou EMPLOYEE, e nunca podera se logar no projeto Dashboard-admin.

    arquivos impactados e porcentagem de cobertura
     - backend/src/main/java/br/com/atelie/filhosdearuanda/backend/services/UserService.java - 100% - (linha exemplo)

# Frontend Dashboard

# Frontend E-commerce
