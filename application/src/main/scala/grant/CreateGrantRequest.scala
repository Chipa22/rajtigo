package org.aulune.rajtigo
package application
package grant


/** Request to grant a role to a user.
 *  @param user ID of the user to grant the role to.
 *  @param role role to grant, formatted `{namespace}.{name}`.
 *  @param resource resource to scope the grant to, absent for a global grant.
 */
final case class CreateGrantRequest(
    user: String,
    role: String,
    resource: Option[ResourceReference],
)
