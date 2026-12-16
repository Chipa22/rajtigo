package org.aulune.rajtigo
package domain
package permission


/** Identity of a permission.
 *  @param namespace permission namespace.
 *  @param name permission name.
 */
final case class PermissionId(
    namespace: Namespace,
    name: PermissionName,
):
  /** Encodes this as a `{namespace}.{name}` string. */
  lazy val encoded: String = s"$namespace.$name"


object PermissionId:
  /** Parses a `{namespace}.{name}` string produced by [[PermissionId.encoded]]. */
  def decode(id: String): Option[PermissionId] = id.split("\\.", 2) match
    case Array(namespace, name) =>
      for
        ns <- Namespace(namespace)
        nm <- PermissionName(name)
      yield PermissionId(ns, nm)
    case _ => None
