package org.aulune.rajtigo
package application
package permission


/** Request to register a permission.
 *  @param namespace permission namespace.
 *  @param name permission name.
 *  @param description human-readable description.
 *  @param resourceTypes resource types this permission can be scoped to when
 *    granted, each formatted `{namespace}.{name}`.
 */
final case class CreatePermissionRequest(
    namespace: String,
    name: String,
    description: String,
    resourceTypes: Seq[String] = Nil,
)
