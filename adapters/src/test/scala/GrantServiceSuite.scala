package org.aulune.rajtigo
package adapters
package grant

import application.grant.*
import domain.*
import domain.grant.*
import domain.permission.*
import domain.resource.*
import domain.role.*
import cats.effect.IO
import cats.effect.unsafe.implicits.global
import org.typelevel.log4cats.LoggerFactory
import org.typelevel.log4cats.slf4j.Slf4jFactory
import java.time.Instant
import GrantServiceErrorResponses as Errors

final class GrantServiceSuite extends munit.FunSuite:
  private given LoggerFactory[IO] = Slf4jFactory.create[IO]
  private val kitchen = Namespace.unsafe("kitchen")
  private val system = Namespace.unsafe("rajtigo")
  private val description = Description.unsafe("Example")
  private val namespaceType = ResourceType.unsafe(system, ResourceTypeName.unsafe("namespace"), description)
  private val manage = Permission.unsafe(system, PermissionName.unsafe("manage_namespace"), description, Set(namespaceType.id))
  private val owner = Role.unsafe(system, RoleName.unsafe("owner"), description, Set(manage.id), Set(namespaceType.id))
  private val ownership = NamespaceOwnership(manage, namespaceType, owner)
  private val kitchenScope = Resource(namespaceType.id, ResourceId.unsafe("kitchen"))
  private val recipeType = ResourceTypeId(kitchen, ResourceTypeName.unsafe("recipe"))
  private val recipe = Resource(recipeType, ResourceId.unsafe("42"))
  private val write = PermissionId(kitchen, PermissionName.unsafe("write"))
  private val editor = Role.unsafe(kitchen, RoleName.unsafe("editor"), description, Set(write), Set(recipeType))
  private val reference = ResourceReference("kitchen.recipe", "42")
  private val request = CreateGrantRequest("alice", "kitchen.editor", Some(reference))
  private val check = CheckPermissionRequest("kitchen.write", Some(reference))
  private val alice = UserId("alice")
  private val manager = UserId("manager")
  private val original = Grant.unsafe(alice, editor, Some(recipe), Instant.EPOCH)

  private class Fixture:
    var stored = Option.empty[Grant]
    var checks = List.empty[(UserId, PermissionId, Option[Resource])]
    var writes = 0

    val verifier = new AccessTokenVerifier[IO]:
      def decode(token: String) = IO.pure(Map("admin-token" -> manager, "user-token" -> alice).get(token))

    val roles = new RoleRepository[IO]:
      def persist(role: Role) = IO.raiseError(new AssertionError("Unexpected role creation"))
      def get(id: RoleId) = IO.pure(Option.when(id == editor.id)(editor))

    val grants = new GrantRepository[IO]:
      def persist(grant: Grant): IO[Either[GrantConstraint, Grant]] = IO {
        writes += 1
        stored = Some(grant)
        Right(grant)
      }
      def get(id: GrantId) = IO(stored.filter(_.id == id))
      def revoke(id: GrantId) = IO {
        writes += 1
        val exists = stored.exists(_.id == id)
        if exists then stored = None
        exists
      }

    val permissions = new PermissionRepository[IO]:
      def persist(p: Permission) = IO.raiseError(new AssertionError("Unexpected permission creation"))
      def get(id: PermissionId) = IO.raiseError(new AssertionError("Unexpected permission lookup"))
      def hasPermission(u: UserId, p: PermissionId, scope: Option[Resource]) = IO {
        checks = checks :+ (u, p, scope)
        if p == manage.id then Some(u == manager && scope.contains(kitchenScope))
        else if p == write then Some(u == alice && scope.contains(recipe))
        else None
      }

    val api = GrantServiceImpl.build[IO](ownership, roles, grants, permissions, verifier).unsafeRunSync()

  test("namespace names and qualified role names reject malformed input") {
    assertEquals(RoleId.decode("kitchen.editor"), Some(editor.id))
    List("editor", "kitchen.", ".editor", "a.b.c", "Kitchen.editor", "kitchen2.editor")
      .foreach(value => assertEquals(RoleId.decode(value), None))
  }

  test("roles cannot refer to permissions or resource types outside their namespace") {
    assert(editor.update(permissions = Set(manage.id)).isEmpty)
    assert(editor.update(resourceTypes = Set(namespaceType.id)).isEmpty)
    assert(editor.update(namespace = system).isEmpty)
  }

  test("global and resource-specific roles require different scopes") {
    val globalRole = editor.update(resourceTypes = Set.empty).get
    assert(Grant(alice, editor, None, Instant.EPOCH).isEmpty)
    assert(Grant(alice, editor, Some(kitchenScope), Instant.EPOCH).isEmpty)
    assert(Grant(alice, globalRole, Some(recipe), Instant.EPOCH).isEmpty)
    val globalGrant = Grant(alice, globalRole, None, Instant.EPOCH).get
    assertEquals(GrantId.decode(globalGrant.id.encoded), Some(globalGrant.id))
    assertEquals(GrantId.decode(original.id.encoded), Some(original.id))
  }

  test("invalid credentials cannot read or change grants") {
    val f = new Fixture
    assertEquals(f.api.create(request, "bad").unsafeRunSync(), Left(Unauthenticated))
    assertEquals(f.api.get(original.id.encoded, "bad").unsafeRunSync(), Left(Unauthenticated))
    assertEquals(f.api.delete(original.id.encoded, "bad").unsafeRunSync(), Left(Unauthenticated))
    assertEquals(f.api.checkPermission("alice", check, "bad").unsafeRunSync(), Left(Unauthenticated))
    assert(f.checks.isEmpty)
    assertEquals(f.writes, 0)
  }

  test("a user can check their own permission on exactly the requested resource") {
    val f = new Fixture
    val result = f.api.checkPermission("alice", check, "user-token").unsafeRunSync()
    assertEquals(result, Right(CheckPermissionResponse("alice", "kitchen.write", Some(reference), true)))
    assertEquals(f.checks, List((alice, write, Option(recipe))))
    val another = check.copy(resource = Some(reference.copy(resourceId = "43")))
    assertEquals(f.api.checkPermission("alice", another, "user-token").unsafeRunSync().map(_.granted), Right(false))
  }

  test("inspecting another user requires management rights in the target namespace") {
    val f = new Fixture
    val denied = f.api.checkPermission("manager", check, "user-token").unsafeRunSync()
    assertEquals(denied, Left(Errors.PermissionManagementDenied))
    assertEquals(f.checks, List((alice, manage.id, Option(kitchenScope))))
    val allowed = f.api.checkPermission("alice", check, "admin-token").unsafeRunSync()
    assertEquals(allowed.map(_.granted), Right(true))
    assertEquals(f.checks.tail, List((manager, manage.id, Option(kitchenScope)), (alice, write, Option(recipe))))
  }

  test("a missing permission is distinguished from a denied permission") {
    val f = new Fixture
    val missing = check.copy(permission = "kitchen.unknown")
    assertEquals(f.api.checkPermission("alice", missing, "user-token").unsafeRunSync(), Left(Errors.PermissionNotFound))
  }

  test("malformed permission and resource references are rejected before permission lookup") {
    val f = new Fixture
    val malformed = check.copy(permission = "write")
    assertEquals(f.api.checkPermission("alice", malformed, "user-token").unsafeRunSync(), Left(Errors.InvalidPermission))
    val invalid = check.copy(resource = Some(reference.copy(resourceId = "bad/value")))
    assertEquals(f.api.checkPermission("alice", invalid, "user-token").unsafeRunSync(), Left(Errors.InvalidResourceReference))
    assert(f.checks.isEmpty)
  }

  test("a user can read their grant but cannot create or revoke it") {
    val f = new Fixture
    f.stored = Some(original)
    val key = original.id.encoded
    assertEquals(f.api.get(key, "user-token").unsafeRunSync().map(_.name), Right("grants/" + key))
    assertEquals(f.api.create(request, "user-token").unsafeRunSync(), Left(Errors.PermissionManagementDenied))
    assertEquals(f.api.delete(key, "user-token").unsafeRunSync(), Left(Errors.PermissionManagementDenied))
    assertEquals(f.writes, 0)
  }

  test("namespace manager can grant and revoke only within the managed namespace") {
    val f = new Fixture
    val other = request.copy(role = "other.editor")
    assertEquals(f.api.create(other, "admin-token").unsafeRunSync(), Left(Errors.PermissionManagementDenied))
    assertEquals(f.writes, 0)
    val result = f.api.create(request, "admin-token").unsafeRunSync().toOption.get
    assertEquals(result.name, "grants/kitchen.editor~recipe~42~alice")
    assertEquals(result.resource, Some(reference))
    assertEquals(f.stored.map(_.id), Some(original.id))
    assertEquals(f.api.delete(original.id.encoded, "admin-token").unsafeRunSync(), Right(()))
    assertEquals(f.api.get(original.id.encoded, "user-token").unsafeRunSync(), Left(Errors.GrantNotFound))
    assertEquals(f.writes, 2)
  }

  test("missing role or mismatched scope does not create a grant") {
    val f = new Fixture
    val unknown = request.copy(role = "kitchen.unknown")
    assertEquals(f.api.create(unknown, "admin-token").unsafeRunSync(), Left(Errors.RoleNotFound))
    val wrong = reference.copy(resourceType = "kitchen.menu")
    for scope <- List(None, Some(wrong)) do
      assertEquals(f.api.create(request.copy(resource = scope), "admin-token").unsafeRunSync(), Left(Errors.InvalidResourceReference))
    assertEquals(f.writes, 0)
  }
