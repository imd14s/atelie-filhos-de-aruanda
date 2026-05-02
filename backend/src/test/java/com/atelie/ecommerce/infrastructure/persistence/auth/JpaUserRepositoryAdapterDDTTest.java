package com.atelie.ecommerce.infrastructure.persistence.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;

@ExtendWith(MockitoExtension.class)
class JpaUserRepositoryAdapterDDTTest {

@Mock
private JpaUserRepository jpaUserRepository;

@InjectMocks
private JpaUserRepositoryAdapter adapter;

private Pageable pageable;

@BeforeEach
void setUp() {
pageable = PageRequest.of(0, 10);
}

@Nested
@DisplayName("Busca de Usuários")
class FindUsers {

@ParameterizedTest
@MethodSource("provideFindScenarios")
@DisplayName("[CF/BC] {0}")
void findByEmail_Scenarios(FindScenario scenario) {
if (scenario.entity() != null) {
when(jpaUserRepository.findByEmail(scenario.email())).thenReturn(Optional.of(scenario.entity()));
} else {
when(jpaUserRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
}

Optional<User> result = adapter.findByEmail(scenario.email());

if (scenario.exists()) {
assertTrue(result.isPresent());
assertEquals(scenario.email(), result.get().getEmail());
} else {
assertTrue(result.isEmpty());
}
}

static Stream<FindScenario> provideFindScenarios() {
UserEntity entity = new UserEntity();
entity.setEmail("found@test.com");
entity.setName("Found User");
entity.setRole("CUSTOMER");

return Stream.of(new FindScenario("CF: Usuário localizado por email", "found@test.com", true, entity),
new FindScenario("BC: Usuário não localizado", "missing@test.com", false, null));
}

record FindScenario(String description, String email, boolean exists, UserEntity entity) {
}
}

@Nested
@DisplayName("Persistência de Usuários")
class PersistenceUsers {

@ParameterizedTest
@MethodSource("provideSaveScenarios")
@DisplayName("[CF/FE] {0}")
void save_Scenarios(SaveScenario scenario) {
if (scenario.shouldFail()) {
when(jpaUserRepository.save(any(UserEntity.class))).thenThrow(new RuntimeException("DB Error"));
assertThrows(RuntimeException.class, () -> adapter.save(scenario.user()));
} else {
when(jpaUserRepository.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

User result = adapter.save(scenario.user());

assertNotNull(result);
assertEquals(scenario.user().getEmail(), result.getEmail());
verify(jpaUserRepository, times(1)).save(any(UserEntity.class));
}
}

static Stream<SaveScenario> provideSaveScenarios() {
User user = User.builder().email("save@test.com").name("Save User").role(Role.CUSTOMER).build();

return Stream.of(new SaveScenario("CF: Salvar usuário com sucesso", user, false),
new SaveScenario("FE: Erro de banco ao salvar", user, true));
}

record SaveScenario(String description, User user, boolean shouldFail) {
}
}

@Nested
@DisplayName("Busca por Documento (CPF/CNPJ)")
class FindByDocument {

@ParameterizedTest
@MethodSource("provideDocumentScenarios")
@DisplayName("[CF/BC/ER] {0}")
void findByDocument_Scenarios(DocumentScenario scenario) {
if (scenario.found()) {
UserEntity entity = createUserEntity(scenario.document(), scenario.documentType());
when(jpaUserRepository.findByDocument(scenario.document())).thenReturn(Optional.of(entity));
} else {
when(jpaUserRepository.findByDocument(scenario.document())).thenReturn(Optional.empty());
}

Optional<User> result = adapter.findByDocument(scenario.document());

if (scenario.found()) {
assertTrue(result.isPresent());
assertEquals(scenario.document(), result.get().getDocument());
} else {
assertTrue(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideDocumentTypeAndDocumentScenarios")
@DisplayName("[CF/BC] {0}")
void findByDocumentTypeAndDocument_Scenarios(DocumentTypeAndDocumentScenario scenario) {
if (scenario.found()) {
UserEntity entity = createUserEntity(scenario.document(), scenario.documentType());
when(jpaUserRepository.findByDocumentTypeAndDocument(scenario.documentType(), scenario.document()))
.thenReturn(Optional.of(entity));
} else {
when(jpaUserRepository.findByDocumentTypeAndDocument(scenario.documentType(), scenario.document()))
.thenReturn(Optional.empty());
}

Optional<User> result = adapter.findByDocumentTypeAndDocument(scenario.documentType(), scenario.document());

if (scenario.found()) {
assertTrue(result.isPresent());
assertEquals(scenario.documentType(), result.get().getDocumentType());
} else {
assertTrue(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideDocumentContainingScenarios")
@DisplayName("[CF/BC] {0}")
void findByDocumentContaining_Scenarios(DocumentContainingScenario scenario) {
List<UserEntity> entities = scenario.found() ? List.of(createUserEntity("12345678901", "CPF")) : List.of();
when(jpaUserRepository.findByDocumentContaining(scenario.partialDocument())).thenReturn(entities);

List<User> result = adapter.findByDocumentContaining(scenario.partialDocument());

if (scenario.found()) {
assertFalse(result.isEmpty());
assertEquals(1, result.size());
} else {
assertTrue(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideDocumentTypeScenarios")
@DisplayName("[CF/BC] {0}")
void findByDocumentType_Scenarios(DocumentTypeScenario scenario) {
List<UserEntity> entities = scenario.found() ? List.of(createUserEntity("12345678901", scenario.documentType()))
: List.of();
when(jpaUserRepository.findByDocumentType(scenario.documentType())).thenReturn(entities);

List<User> result = adapter.findByDocumentType(scenario.documentType());

if (scenario.found()) {
assertFalse(result.isEmpty());
} else {
assertTrue(result.isEmpty());
}
}

static Stream<DocumentScenario> provideDocumentScenarios() {
return Stream.of(new DocumentScenario("CF: Busca por CPF encontrada", "12345678901", "CPF", true),
new DocumentScenario("CF: Busca por CNPJ encontrada", "12345678000199", "CNPJ", true),
new DocumentScenario("BC: Documento não encontrado", "00000000000", "CPF", false),
new DocumentScenario("ER: Documento nulo", null, "CPF", false));
}

static Stream<DocumentTypeAndDocumentScenario> provideDocumentTypeAndDocumentScenarios() {
return Stream.of(
new DocumentTypeAndDocumentScenario("CF: CPF encontrado por tipo e número", "CPF", "12345678901", true),
new DocumentTypeAndDocumentScenario("CF: CNPJ encontrado por tipo e número", "CNPJ", "12345678000199", true),
new DocumentTypeAndDocumentScenario("BC: Combinação não encontrada", "CPF", "00000000000", false));
}

static Stream<DocumentContainingScenario> provideDocumentContainingScenarios() {
return Stream.of(new DocumentContainingScenario("CF: CPF parcial encontrado", "123", true),
new DocumentContainingScenario("BC: Nenhum documento contém parcial", "999", false));
}

static Stream<DocumentTypeScenario> provideDocumentTypeScenarios() {
return Stream.of(new DocumentTypeScenario("CF: Usuários com CPF", "CPF", true),
new DocumentTypeScenario("CF: Usuários com CNPJ", "CNPJ", true),
new DocumentTypeScenario("BC: Nenhum usuário com tipo", "OTHER", false));
}

record DocumentScenario(String description, String document, String documentType, boolean found) {
}

record DocumentTypeAndDocumentScenario(String description, String documentType, String document,
boolean found) {
}

record DocumentContainingScenario(String description, String partialDocument, boolean found) {
}

record DocumentTypeScenario(String description, String documentType, boolean found) {
}
}

@Nested
@DisplayName("Filtros por Status (Ativo, Inativo, Bloqueado)")
class FindByStatus {

@ParameterizedTest
@MethodSource("provideActiveScenarios")
@DisplayName("[CF/BC/ER] {0}")
void findByActive_Scenarios(ActiveScenario scenario) {
Page<UserEntity> page = scenario.found()
? new PageImpl<>(List.of(createActiveUserEntity(scenario.active())))
: new PageImpl<>(List.of());
when(jpaUserRepository.findByActive(scenario.active(), pageable)).thenReturn(page);

Page<User> result = adapter.findByActive(scenario.active(), pageable);

if (scenario.found()) {
assertFalse(result.isEmpty());
assertEquals(scenario.active(), result.getContent().get(0).getActive());
} else {
assertTrue(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideRoleAndActiveScenarios")
@DisplayName("[CF/BC] {0}")
void findByRoleAndActive_Scenarios(RoleAndActiveScenario scenario) {
Page<UserEntity> page = scenario.found()
? new PageImpl<>(List.of(createActiveUserEntity(scenario.active())))
: new PageImpl<>(List.of());
when(jpaUserRepository.findByRoleAndActive(scenario.role().name(), scenario.active(), pageable)).thenReturn(page);

Page<User> result = adapter.findByRoleAndActive(scenario.role(), scenario.active(), pageable);

if (scenario.found()) {
assertFalse(result.isEmpty());
} else {
assertTrue(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideCountByActiveScenarios")
@DisplayName("[CF/BC] {0}")
void countByActive_Scenarios(CountByActiveScenario scenario) {
when(jpaUserRepository.countByActive(scenario.active())).thenReturn(scenario.count());

long result = adapter.countByActive(scenario.active());

assertEquals(scenario.count(), result);
}

@ParameterizedTest
@MethodSource("provideCountByRoleAndActiveScenarios")
@DisplayName("[CF/BC] {0}")
void countByRoleAndActive_Scenarios(CountByRoleAndActiveScenario scenario) {
when(jpaUserRepository.countByRoleAndActive(scenario.role().name(), scenario.active()))
.thenReturn(scenario.count());

long result = adapter.countByRoleAndActive(scenario.role(), scenario.active());

assertEquals(scenario.count(), result);
}

static Stream<ActiveScenario> provideActiveScenarios() {
return Stream.of(new ActiveScenario("CF: Usuários ativos encontrados", true, true),
new ActiveScenario("CF: Usuários inativos encontrados", false, true),
new ActiveScenario("BC: Nenhum usuário com status", true, false));
}

static Stream<RoleAndActiveScenario> provideRoleAndActiveScenarios() {
return Stream.of(new RoleAndActiveScenario("CF: Clientes ativos", Role.CUSTOMER, true, true),
new RoleAndActiveScenario("CF: Clientes inativos", Role.CUSTOMER, false, true),
new RoleAndActiveScenario("BC: Nenhum admin ativo", Role.ADMIN, true, false));
}

static Stream<CountByActiveScenario> provideCountByActiveScenarios() {
return Stream.of(new CountByActiveScenario("CF: Contar ativos", true, 5L),
new CountByActiveScenario("CF: Contar inativos", false, 3L),
new CountByActiveScenario("BC: Zero usuários ativos", true, 0L));
}

static Stream<CountByRoleAndActiveScenario> provideCountByRoleAndActiveScenarios() {
return Stream.of(new CountByRoleAndActiveScenario("CF: Contar clientes ativos", Role.CUSTOMER, true, 10L),
new CountByRoleAndActiveScenario("CF: Contar admins inativos", Role.ADMIN, false, 2L),
new CountByRoleAndActiveScenario("BC: Zero clientes ativos", Role.CUSTOMER, true, 0L));
}

record ActiveScenario(String description, Boolean active, boolean found) {
}

record RoleAndActiveScenario(String description, Role role, Boolean active, boolean found) {
}

record CountByActiveScenario(String description, Boolean active, long count) {
}

record CountByRoleAndActiveScenario(String description, Role role, Boolean active, long count) {
}
}

@Nested
@DisplayName("Ordenações (Criação, Atualização)")
class OrderingTests {

@ParameterizedTest
@MethodSource("provideCreatedAtOrderingScenarios")
@DisplayName("[CF] {0}")
void findAllOrderByCreatedAt_Scenarios(OrderingScenario scenario) {
Page<UserEntity> page = new PageImpl<>(List.of(createUserEntity("test@test.com", "CPF")));
if (scenario.ascending()) {
when(jpaUserRepository.findAllOrderByCreatedAtAsc(pageable)).thenReturn(page);
Page<User> result = adapter.findAllOrderByCreatedAtAsc(pageable);
assertFalse(result.isEmpty());
} else {
when(jpaUserRepository.findAllOrderByCreatedAtDesc(pageable)).thenReturn(page);
Page<User> result = adapter.findAllOrderByCreatedAtDesc(pageable);
assertFalse(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideUpdatedAtOrderingScenarios")
@DisplayName("[CF] {0}")
void findAllOrderByUpdatedAt_Scenarios(OrderingScenario scenario) {
Page<UserEntity> page = new PageImpl<>(List.of(createUserEntity("test@test.com", "CPF")));
if (scenario.ascending()) {
when(jpaUserRepository.findAllOrderByUpdatedAtAsc(pageable)).thenReturn(page);
Page<User> result = adapter.findAllOrderByUpdatedAtAsc(pageable);
assertFalse(result.isEmpty());
} else {
when(jpaUserRepository.findAllOrderByUpdatedAtDesc(pageable)).thenReturn(page);
Page<User> result = adapter.findAllOrderByUpdatedAtDesc(pageable);
assertFalse(result.isEmpty());
}
}

@ParameterizedTest
@MethodSource("provideRoleOrderingScenarios")
@DisplayName("[CF] {0}")
void findByRoleOrderByCreatedAt_Scenarios(RoleOrderingScenario scenario) {
Page<UserEntity> page = new PageImpl<>(List.of(createUserEntity("test@test.com", "CPF")));
if (scenario.ascending()) {
when(jpaUserRepository.findByRoleOrderByCreatedAtAsc(scenario.role().name(), pageable)).thenReturn(page);
Page<User> result = adapter.findByRoleOrderByCreatedAtAsc(scenario.role(), pageable);
assertFalse(result.isEmpty());
} else {
when(jpaUserRepository.findByRoleOrderByCreatedAtDesc(scenario.role().name(), pageable)).thenReturn(page);
Page<User> result = adapter.findByRoleOrderByCreatedAtDesc(scenario.role(), pageable);
assertFalse(result.isEmpty());
}
}

static Stream<OrderingScenario> provideCreatedAtOrderingScenarios() {
return Stream.of(new OrderingScenario("CF: Ordenar por createdAt ASC", true),
new OrderingScenario("CF: Ordenar por createdAt DESC", false));
}

static Stream<OrderingScenario> provideUpdatedAtOrderingScenarios() {
return Stream.of(new OrderingScenario("CF: Ordenar por updatedAt ASC", true),
new OrderingScenario("CF: Ordenar por updatedAt DESC", false));
}

static Stream<RoleOrderingScenario> provideRoleOrderingScenarios() {
return Stream.of(new RoleOrderingScenario("CF: Ordenar customers por createdAt ASC", Role.CUSTOMER, true),
new RoleOrderingScenario("CF: Ordenar customers por createdAt DESC", Role.CUSTOMER, false),
new RoleOrderingScenario("CF: Ordenar admins por createdAt ASC", Role.ADMIN, true),
new RoleOrderingScenario("CF: Ordenar admins por createdAt DESC", Role.ADMIN, false));
}

record OrderingScenario(String description, boolean ascending) {
}

record RoleOrderingScenario(String description, Role role, boolean ascending) {
}
}

@Nested
@DisplayName("Paginação")
class PaginationTests {

@ParameterizedTest
@MethodSource("providePaginationScenarios")
@DisplayName("[CF/BC] {0}")
void pagination_Scenarios(PaginationScenario scenario) {
Page<UserEntity> page = scenario.hasContent()
? new PageImpl<>(List.of(createUserEntity("test@test.com", "CPF")), pageable, scenario.totalElements())
: new PageImpl<>(List.of(), pageable, 0);

when(jpaUserRepository.findAll(pageable)).thenReturn(page);

Page<User> result = adapter.findAll(pageable);

assertEquals(scenario.expectedPageSize(), result.getNumberOfElements());
assertEquals(scenario.totalElements(), result.getTotalElements());
}

static Stream<PaginationScenario> providePaginationScenarios() {
return Stream.of(new PaginationScenario("CF: Página com elementos", true, 1, 10),
new PaginationScenario("CF: Página vazia", false, 0, 0),
new PaginationScenario("BC: Múltiplos elementos", true, 10, 100));
}

record PaginationScenario(String description, boolean hasContent, int expectedPageSize, long totalElements) {
}
}

private UserEntity createUserEntity(String document, String documentType) {
UserEntity entity = new UserEntity();
entity.setId(UUID.randomUUID());
entity.setEmail("test@test.com");
entity.setName("Test User");
entity.setRole("CUSTOMER");
entity.setDocument(document);
entity.setDocumentType(documentType);
entity.setActive(true);
entity.setCreatedAt(LocalDateTime.now());
entity.setUpdatedAt(LocalDateTime.now());
return entity;
}

private UserEntity createActiveUserEntity(Boolean active) {
UserEntity entity = new UserEntity();
entity.setId(UUID.randomUUID());
entity.setEmail("test@test.com");
entity.setName("Test User");
entity.setRole("CUSTOMER");
entity.setActive(active);
entity.setCreatedAt(LocalDateTime.now());
entity.setUpdatedAt(LocalDateTime.now());
return entity;
}
}