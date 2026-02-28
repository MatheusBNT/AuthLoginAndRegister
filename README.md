# Auth Login e Register
## Descrição
Este repositório tem o objetivo de mostrar e explicar
um sistema de autenticação de Login e Cadastro de usuários
usando Spring Security e autenticação JWT.

## Estrutura Geral

controller → Recebe as requisições HTTP\
dtos → Objetos de transferência de dados\
enums → Tipos enumerados (ex: Roles)\
model → Entidade do banco de dados\
repository → Acesso ao banco\
security → Toda a lógica de segurança\
services → Regras de negócio

## Dtos

### AuthenticationDto

Recebe os dados de login do cliente:
    
    public record AuthenticationDto(String username, String password) {}
Quando o cliente faz POST em /auth/login, ele manda um JSON assim:
    
    {
    "username": "matheus",
    "password": "123456"
    }
Esse DTO recebe exatamente esses dois campos. O `@Valid` no controller garante que nenhum dos dois venha nulo ou vazio.

### RegisterDto

Recebe os dados de cadastro de um novo usuário:

    public record RegisterDto(String username, String password, Roles role) {}
Inclui o campo role para definir se o usuário será ADMIN ou USER por exemplo. O JSON enviado seria:
    
    {
    "username": "matheus",
    "password": "123456",
    "role": "ADMIN"
    }

### LoginResponseDto

Esse é o único DTO de resposta, ou seja, é o que a API devolve para o cliente após o login bem-sucedido:

    public record LoginResponseDto(String token) {}
Após autenticar, o controller gera o JWT e devolve assim:
    
    {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6..."
    }

O cliente guarda esse token e manda em toda requisição futura no header `Authorization`.

## TokenService

Responsável por criar e validar JWTs usando a biblioteca

    auth0/java-jwt.generateToken(User user)
Usa o algoritmo HMAC256 com uma chave secreta (lida do application.properties via @Value). O token carrega:

- Issuer: identifica quem emitiu o token ("auth-login-api")
- Subject: o username do usuário
- ExpiresAt: data de expiração gerada por genExpirationDate()


    validateToken(String token)
Verifica se o token é válido (assinatura, expiração, issuer) e retorna o subject (username). Se qualquer coisa estiver errada, captura JWTVerificationException e retorna string vazia.
A chave secreta fica no application.properties como api.security.token.secret e nunca deve ser commitada no repositório.

## AuthenticationService

Implementa UserDetailsService, que é uma interface do Spring Security com um único método:

O Spring Security chama esse método automaticamente durante o processo de autenticação `authenticationManager.authenticate()`. Aqui ele simplesmente delega para o `userRepository.findByUsername(username)`.

Para isso funcionar, a classe `User` (model) precisa implementar `UserDetails`, fornecendo métodos como `getPassword()`, `getAuthorities()`, `isAccountNonExpired()`, etc.

## SecurityFilter

Esse filtro roda em toda requisição que chega na API. Ele estende OncePerRequestFilter, que garante execução apenas uma vez por request.
O fluxo é:

1. Chama
   `recoverToken(request)`
   que pega o header Authorization e remove o prefixo "Bearer "

2. Se o token não for nulo, chama:
   `tokenService.validateToken(token)`
   para validar e extrair o subject (username)

3. Busca o usuário no banco pelo username

4. Cria um `UsernamePasswordAuthenticationToken` com o usuário e suas authorities (roles)

5. Seta essa autenticação no SecurityContextHolder, que é onde o Spring Security armazena quem está autenticado na requisição atual

Sem esse filtro, o Spring não saberia quem está fazendo a requisição.

## SecurityConfiguration

Essa é a classe central de configuração de segurança. Cada linha aqui tem um papel fundamental:

`.csrf(csrf -> csrf.disable())`
→ Desabilita proteção CSRF porque a API é stateless e usa JWT. CSRF só faz sentido com sessões/cookies.

`.sessionManagement(session
-> session.sessionCreationPolicy(STATELESS))` → Diz ao Spring para não criar sessões HTTP. Cada requisição deve se autenticar pelo token JWT.

`.authorizeHttpRequests(...)`
→ Define as regras de acesso:

`/auth/login
/auth/register`
→ liberados para todos (sem autenticação)

`/users` POST → apenas quem tem role ADMIN
Qualquer outra rota → precisa estar autenticado

`.addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)`
→ Registra o filtro JWT antes do filtro padrão do Spring, garantindo que o token seja validado primeiro.

`passwordEncoder()`
→ Registra o BCrypt como encoder padrão, usado para encriptar e verificar senhas.

`authenticationManager()`
→ Expõe o AuthenticationManager como bean para ser injetado no controller.


## AuthenticationController

Esse controller expõe dois endpoints públicos: 

/login

    @PostMapping("/login")
    public ResponseEntity login(@RequestBody @Valid AuthenticationDto data)

O que acontece aqui é uma sequência muito importante. Primeiro, ele cria um UsernamePasswordAuthenticationToken com username e senha recebidos. Depois passa isso para o authenticationManager.authenticate(), que internamente chama o AuthenticationService (que implementa UserDetailsService) para buscar o usuário no banco e comparar a senha. Se a autenticação for bem-sucedida, gera um JWT e retorna dentro de um LoginResponseDto.

/register

    @PostMapping("/register")
    public ResponseEntity register(@RequestBody @Valid RegisterDto data)

Verifica se o username já existe no banco. Se existir, retorna 400 Bad Request. Se não existir, encripta a senha com BCrypt e salva o novo usuário. Esse passo de encriptar a senha é crítico — nunca salvar senha em texto puro.