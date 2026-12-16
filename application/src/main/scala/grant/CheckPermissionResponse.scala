package org.aulune.rajtigo
package application
package grant


/** Result of a permission check.
 *  @param user ID of the checked user.
 *  @param permission checked permission, formatted `{namespace}.{name}`.
 *  @param resource resource the check was scoped to, absent for a global check.
 *  @param granted whether the user effectively holds the permission.
 */
final case class CheckPermissionResponse(
    user: String,
    permission: String,
    resource: Option[ResourceReference],
    granted: Boolean,
)
