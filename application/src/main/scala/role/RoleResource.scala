package org.aulune.rajtigo
package application
package role


/** Representation of a registered role.
 *  @param namespace namespace of the owning service.
 *  @param name role name.
 *  @param description human-readable description.
 *  @param permissions permissions this role grants, each formatted
 *    `{namespace}.{name}`.
 *  @param resourceTypes resource types this role can be scoped to when granted,
 *    each formatted `{namespace}.{name}`. Empty means the role is global-only.
 */
final case class RoleResource(
    namespace: String,
    name: String,
    description: String,
    permissions: Seq[String],
    resourceTypes: Seq[String],
)
