package org.aulune.rajtigo
package api
package permission


import application.permission.CreatePermissionRequest
import application.permission.PermissionResource


/** DTO examples for permissions. */
private[permission] object Examples:
  val CreatePermissionRequestExample: CreatePermissionRequest =
    CreatePermissionRequest(
      namespace = "kuirlibro",
      name = "recipes_write",
      description = "Allows creating and editing recipes.",
      resourceTypes = Seq("kuirlibro.recipe"),
    )

  val PermissionResourceExample: PermissionResource = PermissionResource(
    namespace = "kuirlibro",
    name = "recipes_write",
    description = "Allows creating and editing recipes.",
    resourceTypes = Seq("kuirlibro.recipe"),
  )
