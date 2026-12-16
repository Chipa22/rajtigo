package org.aulune.rajtigo
package domain
package permission

import resource.ResourceTypeId


/** Permission that can be granted to users.
 *  @param namespace namespace of permission.
 *  @param name permission name.
 *  @param description human-readable description.
 *  @param resourceTypes resource types this permission can be scoped to. Empty
 *    means the permission is global.
 */
final case class Permission private (
    namespace: Namespace,
    name: PermissionName,
    description: Description,
    resourceTypes: Set[ResourceTypeId],
):
  /** Identity of this permission. */
  lazy val id: PermissionId = PermissionId(namespace, name)

  /** Copies with validation. */
  def update(
      namespace: Namespace = namespace,
      name: PermissionName = name,
      description: Description = description,
      resourceTypes: Set[ResourceTypeId] = resourceTypes,
  ): Option[Permission] = Permission(
    namespace = namespace,
    name = name,
    description = description,
    resourceTypes = resourceTypes,
  )


object Permission:
  /** Returns [[Permission]] with state validation.
   *  @param namespace permission namespace.
   *  @param name permission name.
   *  @param description human-readable description.
   *  @param resourceTypes resource types this permission can be scoped to,
   *    empty if the permission is global-only.
   */
  def apply(
      namespace: Namespace,
      name: PermissionName,
      description: Description,
      resourceTypes: Set[ResourceTypeId],
  ): Option[Permission] = Some(
    new Permission(
      namespace = namespace,
      name = name,
      description = description,
      resourceTypes = resourceTypes,
    ),
  )

  /** Unsafe constructor to use inside always-valid boundary.
   *  @param namespace permission namespace.
   *  @param name permission name.
   *  @param description human-readable description.
   *  @param resourceTypes resource types this permission can be scoped to,
   *    empty if the permission is global-only.
   *  @throws IllegalArgumentException if given params are invalid.
   */
  def unsafe(
      namespace: Namespace,
      name: PermissionName,
      description: Description,
      resourceTypes: Set[ResourceTypeId],
  ): Permission = apply(
    namespace = namespace,
    name = name,
    description = description,
    resourceTypes = resourceTypes,
  ).getOrElse(throw IllegalArgumentException())
