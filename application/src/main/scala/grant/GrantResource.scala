package org.aulune.rajtigo
package application
package grant


/** Representation of a role grant.
 *  @param name resource name, formatted `grants/{grant}`.
 *  @param user ID of the user the role is granted to.
 *  @param role granted role, formatted `{namespace}.{name}`.
 *  @param resource resource the grant is scoped to, absent for a global grant.
 *  @param grantedAt when the role was granted, as an ISO-8601 instant.
 */
final case class GrantResource(
    name: String,
    user: String,
    role: String,
    resource: Option[ResourceReference],
    grantedAt: String,
)
