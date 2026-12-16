package org.aulune.rajtigo
package domain
package grant


import resource.Resource
import resource.ResourceId
import resource.ResourceTypeId
import resource.ResourceTypeName
import role.RoleId


/** Components of a `grant` resource ID.
 *  @param user user the role is granted to.
 *  @param role identity of the granted role.
 *  @param resource resource the grant is scoped to, absent for a global grant.
 *    Its resource type must belong to `role`'s own namespace, as [[role.Role]]
 *    requires of every resource type it can be scoped to.
 */
final case class GrantId(
    user: UserId,
    role: RoleId,
    resource: Option[Resource] = None,
):
  /** Encodes this as an opaque string.
   *  @see [[GrantId.decode]].
   */
  lazy val encoded: String =
    val (resourceTypeNamePart, resourceIdPart) = resource match
      case None      => ("", "")
      case Some(ref) => (ref.resourceType.name, ref.resourceId)
    Seq(role.encoded, resourceTypeNamePart, resourceIdPart, user)
      .mkString(GrantId.Separator)


object GrantId:
  private val Separator = "~"

  /** Parses a grant ID produced by [[GrantId.encoded]]. */
  def decode(id: String): Option[GrantId] = id.split(Separator, 4) match
    case Array(rolePart, "", "", userPart) =>
      RoleId.decode(rolePart).map(GrantId(UserId(userPart), _, None))
    case Array(rolePart, resourceTypeNamePart, resourceIdPart, userPart) =>
      for
        role <- RoleId.decode(rolePart)
        resourceTypeName <- ResourceTypeName(resourceTypeNamePart)
        resourceId <- ResourceId(resourceIdPart)
      yield GrantId(
        UserId(userPart),
        role,
        Some(
          Resource(ResourceTypeId(role.namespace, resourceTypeName), resourceId),
        ),
      )
    case _ => None
