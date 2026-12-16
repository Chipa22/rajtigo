package org.aulune.rajtigo
package application
package permission


/** Representation of a registered permission.
 *  @param namespace permission namespace.
 *  @param name permission name.
 *  @param description human-readable description.
 *  @param resourceTypes resource types this permission can be scoped to when
 *    granted, each formatted `{namespace}.{name}`.
 */
final case class PermissionResource(
    namespace: String,
    name: String,
    description: String,
    resourceTypes: Seq[String],
)
