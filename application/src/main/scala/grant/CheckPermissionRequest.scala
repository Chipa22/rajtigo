package org.aulune.rajtigo
package application
package grant


/** Request to check whether a user effectively holds a permission.
 *  @param permission permission to check, formatted `{namespace}.{name}`.
 *  @param resource resource to scope the check to, absent for a global check.
 */
final case class CheckPermissionRequest(
    permission: String,
    resource: Option[ResourceReference],
)
