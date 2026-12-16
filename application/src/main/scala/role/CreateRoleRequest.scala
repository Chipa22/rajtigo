package org.aulune.rajtigo
package application
package role


/** Request to register a role.
 *  @param namespace namespace of the owning service.
 *  @param name role name.
 *  @param description human-readable description.
 *  @param permissions permissions this role grants, each formatted
 *    `{namespace}.{name}`.
 *  @param resourceTypes resource types this role can be scoped to when granted,
 *    each formatted `{namespace}.{name}`. Empty means the role is global-only.
 */
final case class CreateRoleRequest(
    namespace: String,
    name: String,
    description: String,
    permissions: Seq[String] = Nil,
    resourceTypes: Seq[String] = Nil,
)
