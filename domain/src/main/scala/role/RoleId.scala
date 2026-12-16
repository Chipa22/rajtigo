package org.aulune.rajtigo
package domain
package role


/** Identity of a role.
 *  @param namespace namespace of the owning service.
 *  @param name role name.
 */
final case class RoleId(
    namespace: Namespace,
    name: RoleName,
):
  /** Encodes this as a `{namespace}.{name}` string. */
  lazy val encoded: String = s"$namespace.$name"


object RoleId:
  /** Parses a `{namespace}.{name}` string produced by [[RoleId.encoded]]. */
  def decode(id: String): Option[RoleId] = id.split("\\.", 2) match
    case Array(namespace, name) =>
      for
        ns <- Namespace(namespace)
        nm <- RoleName(name)
      yield RoleId(ns, nm)
    case _ => None
