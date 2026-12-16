package org.aulune.rajtigo
package domain
package grant


import resource.Resource
import role.Role
import role.RoleId

import java.time.Instant


/** Grant of a role to a user, optionally scoped to a resource.
 *  @param user user the role is granted to.
 *  @param role identity of the granted role.
 *  @param resource resource the grant is scoped to. Must be `None` if the role
 *    is global.
 *  @param grantedAt when the role was granted.
 */
final case class Grant private (
    user: UserId,
    role: RoleId,
    resource: Option[Resource],
    grantedAt: Instant,
):
  /** Identity of this grant. */
  lazy val id: GrantId = GrantId(user, role, resource)


object Grant:
  /** Returns [[Grant]] if the resource scoping is consistent with the given
   *  role's applicable resource types.
   *  @param user user the role is granted to.
   *  @param role the role being granted.
   *  @param resource resource the grant is scoped to, `None` for a global
   *    grant.
   *  @param grantedAt when the role was granted.
   */
  def apply(
      user: UserId,
      role: Role,
      resource: Option[Resource],
      grantedAt: Instant,
  ): Option[Grant] =
    val isConsistent = resource match
      case None      => role.resourceTypes.isEmpty
      case Some(ref) => role.resourceTypes.contains(ref.resourceType)
    Option.when(isConsistent)(
      new Grant(
        user = user,
        role = role.id,
        resource = resource,
        grantedAt = grantedAt,
      ),
    )

  /** Unsafe constructor to use inside always-valid boundary.
   *  @param user user the role is granted to.
   *  @param role the role being granted.
   *  @param resource resource the grant is scoped to, `None` for a global
   *    grant.
   *  @param grantedAt when the role was granted.
   *  @throws IllegalArgumentException if the resource scoping is inconsistent
   *    with the role's applicable resource types.
   */
  def unsafe(
      user: UserId,
      role: Role,
      resource: Option[Resource],
      grantedAt: Instant,
  ): Grant = apply(
    user = user,
    role = role,
    resource = resource,
    grantedAt = grantedAt,
  ).getOrElse(throw IllegalArgumentException())
