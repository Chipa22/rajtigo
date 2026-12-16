package org.aulune.rajtigo
package api
package role


import application.role.CreateRoleRequest
import application.role.RoleResource


/** DTO examples for roles. */
private[role] object Examples:
  val CreateRoleRequestExample: CreateRoleRequest = CreateRoleRequest(
    namespace = "kuirlibro",
    name = "recipe_editor",
    description = "Can create and edit recipes.",
    permissions = Seq("kuirlibro.recipes_write"),
    resourceTypes = Seq("kuirlibro.recipe"),
  )

  val RoleResourceExample: RoleResource = RoleResource(
    namespace = "kuirlibro",
    name = "recipe_editor",
    description = "Can create and edit recipes.",
    permissions = Seq("kuirlibro.recipes_write"),
    resourceTypes = Seq("kuirlibro.recipe"),
  )
