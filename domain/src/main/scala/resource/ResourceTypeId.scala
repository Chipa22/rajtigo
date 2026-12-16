package org.aulune.rajtigo
package domain
package resource


/** Identity of a resource type.
 *
 *  @param namespace namespace of the owning service.
 *  @param name resource type name.
 */
final case class ResourceTypeId(
    namespace: Namespace,
    name: ResourceTypeName,
):
  /** Encodes this as a `{namespace}.{name}` string. */
  lazy val encoded: String = s"$namespace.$name"


object ResourceTypeId:
  /** Parses a `{namespace}.{name}` string produced by
   *  [[ResourceTypeId.encoded]].
   */
  def decode(id: String): Option[ResourceTypeId] = id.split("\\.", 2) match
    case Array(namespace, name) =>
      for
        ns <- Namespace(namespace)
        nm <- ResourceTypeName(name)
      yield ResourceTypeId(ns, nm)
    case _ => None
