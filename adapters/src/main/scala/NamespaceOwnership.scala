package org.aulune.rajtigo
package adapters


import domain.permission.Permission
import domain.permission.PermissionConstraint
import domain.permission.PermissionId
import domain.permission.PermissionName
import domain.permission.PermissionRepository
import domain.resource.ResourceType
import domain.resource.ResourceTypeConstraint
import domain.resource.ResourceTypeId
import domain.resource.ResourceTypeName
import domain.resource.ResourceTypeRepository
import domain.role.Role
import domain.role.RoleConstraint
import domain.role.RoleName
import domain.role.RoleRepository
import domain.Namespace
import domain.Description

import cats.syntax.all.given
import cats.MonadThrow
import org.typelevel.log4cats.syntax.given
import org.typelevel.log4cats.Logger
import org.typelevel.log4cats.LoggerFactory


/** Reserved identities that make namespace ownership work: a resource type
 *  representing a namespace, the permission that grants rights to manage a
 *  namespace's permissions, resource types, roles, and grants when scoped to
 *  one, and a role bundling that permission.
 *
 *  There's no separate "register a namespace" step: owning namespace `N` simply
 *  means holding `ownerRole` scoped to `(namespaceResourceType, N)`. Users hold
 *  roles, never permissions directly, so granting namespace ownership means
 *  granting this role, not the permission itself. Granting it for a namespace
 *  no one owns yet is a privileged, out-of-band operation performed via the
 *  `Cli` tool — no HTTP endpoint ever exposes it, so there's no way to claim
 *  someone else's namespace over the API.
 *
 *  @param managePermission the manage-namespace permission.
 *  @param namespaceResourceType the resource type representing a namespace.
 *  @param ownerRole the role bundling `managePermission`, meant to be granted
 *    (scoped to a namespace resource) to make its grantee that namespace's
 *    owner.
 */
final case class NamespaceOwnership(
    managePermission: Permission,
    namespaceResourceType: ResourceType,
    ownerRole: Role,
)


object NamespaceOwnership:
  /** Reserved resource type name representing a namespace. Not configurable:
   *  it's intrinsic to the ownership model, not something an external service
   *  registers.
   */
  private val ResourceTypeNameValue = "namespace"

  /** Reserved resource type description. Not configurable, for the same reason
   *  as [[ResourceTypeNameValue]].
   */
  private val ResourceTypeDescription =
    "A rajtigo namespace, scoping who may manage its permissions, resource " +
      "types, roles, and grants."

  /** Builds the reserved resource type, permission, and role, persisting each
   *  only the first time (every later call, e.g. on every app restart, finds
   *  them already registered and reuses them as-is).
   *  @param namespace namespace the manage-namespace permission and the owner
   *    role live in.
   *  @param permissionName name of the manage-namespace permission.
   *  @param permissionDescription human-readable description of the
   *    manage-namespace permission.
   *  @param roleName name of the reserved role bundling the manage-namespace
   *    permission.
   *  @param roleDescription human-readable description of that role.
   *  @param permissionRepo [[PermissionRepository]] implementation.
   *  @param resourceTypeRepo [[ResourceTypeRepository]] implementation.
   *  @param roleRepo [[RoleRepository]] implementation.
   *  @tparam F effect type.
   *  @throws IllegalArgumentException if incorrect params are given.
   */
  def build[F[_]: MonadThrow: LoggerFactory](
      namespace: String,
      permissionName: String,
      permissionDescription: String,
      roleName: String,
      roleDescription: String,
      permissionRepo: PermissionRepository[F],
      resourceTypeRepo: ResourceTypeRepository[F],
      roleRepo: RoleRepository[F],
  ): F[NamespaceOwnership] =
    given Logger[F] = LoggerFactory[F].getLogger
    for
      resourceType <- MonadThrow[F]
        .fromOption(makeResourceType(namespace), new IllegalArgumentException())
        .onError(_ => error"Namespace resource type was invalid.")
      persistedResourceType <- resourceTypeRepo
        .persist(resourceType)
        .onError(_ => error"Couldn't persist namespace resource type.")
        .flatMap {
          case Right(rt)                                   => rt.pure[F]
          case Left(ResourceTypeConstraint.UniqueIdentity) => resourceTypeRepo
              .get(resourceType.namespace, resourceType.name)
              .flatMap(
                MonadThrow[F].fromOption(_, new IllegalStateException()),
              )
        }
      permission <- MonadThrow[F]
        .fromOption(
          makeManagePermission(
            namespace,
            permissionName,
            permissionDescription,
            persistedResourceType.id,
          ),
          new IllegalArgumentException(),
        )
        .onError(_ => error"Manage-namespace permission was invalid.")
      persistedPermission <- permissionRepo
        .persist(permission)
        .onError(_ => error"Couldn't persist manage-namespace permission.")
        .flatMap {
          case Right(p)                                  => p.pure[F]
          case Left(PermissionConstraint.UniqueIdentity) => permissionRepo
              .get(permission.id)
              .flatMap(
                MonadThrow[F].fromOption(_, new IllegalStateException()),
              )
        }
      role <- MonadThrow[F]
        .fromOption(
          makeOwnerRole(
            namespace,
            roleName,
            roleDescription,
            persistedPermission.id,
            persistedResourceType.id,
          ),
          new IllegalArgumentException(),
        )
        .onError(_ => error"Namespace owner role was invalid.")
      persistedRole <- roleRepo
        .persist(role)
        .onError(_ => error"Couldn't persist namespace owner role.")
        .flatMap {
          case Right(r)                            => r.pure[F]
          case Left(RoleConstraint.UniqueIdentity) => roleRepo
              .get(role.id)
              .flatMap(
                MonadThrow[F].fromOption(_, new IllegalStateException()),
              )
        }
      _ <- info"Successfully seeded namespace ownership."
    yield NamespaceOwnership(
      managePermission = persistedPermission,
      namespaceResourceType = persistedResourceType,
      ownerRole = persistedRole,
    )

  private def makeResourceType(namespace: String): Option[ResourceType] =
    for
      ns <- Namespace(namespace)
      nm <- ResourceTypeName(ResourceTypeNameValue)
      desc <- Description(ResourceTypeDescription)
      resourceType <-
        ResourceType(namespace = ns, name = nm, description = desc)
    yield resourceType

  private def makeManagePermission(
      namespace: String,
      name: String,
      description: String,
      namespaceResourceType: ResourceTypeId,
  ): Option[Permission] =
    for
      ns <- Namespace(namespace)
      nm <- PermissionName(name)
      desc <- Description(description)
      permission <- Permission(
        namespace = ns,
        name = nm,
        description = desc,
        resourceTypes = Set(namespaceResourceType),
      )
    yield permission

  private def makeOwnerRole(
      namespace: String,
      name: String,
      description: String,
      managePermission: PermissionId,
      namespaceResourceType: ResourceTypeId,
  ): Option[Role] =
    for
      ns <- Namespace(namespace)
      nm <- RoleName(name)
      desc <- Description(description)
      role <- Role(
        namespace = ns,
        name = nm,
        description = desc,
        permissions = Set(managePermission),
        resourceTypes = Set(namespaceResourceType),
      )
    yield role
