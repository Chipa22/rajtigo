package org.aulune.rajtigo
package api
package resource


import application.resource.CreateResourceTypeRequest
import application.resource.ResourceTypeResource


/** DTO examples for resource types. */
private[resource] object Examples:
  val CreateResourceTypeRequestExample: CreateResourceTypeRequest =
    CreateResourceTypeRequest(
      namespace = "kuirlibro",
      name = "recipe",
      description = "A single recipe.",
    )

  val ResourceTypeResourceExample: ResourceTypeResource = ResourceTypeResource(
    namespace = "kuirlibro",
    name = "recipe",
    description = "A single recipe.",
  )
