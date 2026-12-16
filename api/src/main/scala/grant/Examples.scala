package org.aulune.rajtigo
package api
package grant


import application.grant.CheckPermissionRequest
import application.grant.CheckPermissionResponse
import application.grant.CreateGrantRequest
import application.grant.ResourceReference
import application.grant.GrantResource


/** DTO examples for grants. */
private[grant] object Examples:
  private val UserExample = "00000000-0000-0000-0000-000000000001"

  val ResourceReferenceExample: ResourceReference = ResourceReference(
    resourceType = "kuirlibro.recipe",
    resourceId = "42",
  )

  val CreateGrantRequestExample: CreateGrantRequest = CreateGrantRequest(
    user = UserExample,
    role = "kuirlibro.recipe_editor",
    resource = Some(ResourceReferenceExample),
  )

  val GrantResourceExample: GrantResource = GrantResource(
    name = "grants/kuirlibro.recipe_editor~recipe~" +
      ResourceReferenceExample.resourceId + "~" + UserExample,
    user = UserExample,
    role = "kuirlibro.recipe_editor",
    resource = Some(ResourceReferenceExample),
    grantedAt = "2024-01-01T00:00:00Z",
  )

  val CheckPermissionRequestExample: CheckPermissionRequest =
    CheckPermissionRequest(
      permission = "kuirlibro.recipes_write",
      resource = Some(ResourceReferenceExample),
    )

  val CheckPermissionResponseExample: CheckPermissionResponse =
    CheckPermissionResponse(
      user = UserExample,
      permission = "kuirlibro.recipes_write",
      resource = Some(ResourceReferenceExample),
      granted = true,
    )
