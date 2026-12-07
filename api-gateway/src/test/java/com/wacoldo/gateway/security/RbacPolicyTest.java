package com.wacoldo.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RbacPolicyTest {

    private final RbacPolicy policy = new RbacPolicy();

    @Test
    @DisplayName("login, recuperar y restablecer son públicos")
    void authPublico() {
        assertThat(policy.authorize("POST", "/api/v1/auth/login").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
        assertThat(policy.authorize("POST", "/api/v1/auth/recuperar").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
        assertThat(policy.authorize("POST", "/api/v1/auth/restablecer").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
    }

    @Test
    @DisplayName("el registro público de clientes es público")
    void registroPublico() {
        assertThat(policy.authorize("POST", "/api/v1/usuarios/registro").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
    }

    @Test
    @DisplayName("el catálogo de lectura es público")
    void catalogoLecturaPublico() {
        assertThat(policy.authorize("GET", "/api/v1/productos").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
        assertThat(policy.authorize("GET", "/api/v1/productos/5").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
    }

    @Test
    @DisplayName("la gestión de usuarios exige ROLE_SUPER_ADMIN")
    void usuariosSoloSuperAdmin() {
        var decision = policy.authorize("GET", "/api/v1/usuarios/personal-y-clientes");
        assertThat(decision.type()).isEqualTo(RbacPolicy.Type.ROLES);
        assertThat(decision.roles()).contains("ROLE_SUPER_ADMIN");
        assertThat(decision.roles()).doesNotContain("ROLE_CLIENTE");
    }

    @Test
    @DisplayName("las direcciones requieren autenticación (cualquier rol)")
    void direccionesAutenticado() {
        assertThat(policy.authorize("POST", "/api/v1/usuarios/direcciones").type())
                .isEqualTo(RbacPolicy.Type.AUTHENTICATED);
    }

    @Test
    @DisplayName("crear/editar producto exige rol de staff")
    void productosEscrituraStaff() {
        var decision = policy.authorize("POST", "/api/v1/productos");
        assertThat(decision.type()).isEqualTo(RbacPolicy.Type.ROLES);
        assertThat(decision.roles()).contains("ROLE_ADMIN", "ROLE_VENDEDOR", "ROLE_SUPER_ADMIN");
    }

    @Test
    @DisplayName("el catálogo admin exige ROLE_ADMIN o superior")
    void catalogoAdmin() {
        var decision = policy.authorize("GET", "/api/v1/productos/admin/categorias");
        assertThat(decision.type()).isEqualTo(RbacPolicy.Type.ROLES);
        assertThat(decision.roles()).contains("ROLE_ADMIN", "ROLE_SUPER_ADMIN");
        assertThat(decision.roles()).doesNotContain("ROLE_CLIENTE");
    }

    @Test
    @DisplayName("carrito/pedidos/pagos requieren autenticación")
    void dominiosAutenticados() {
        assertThat(policy.authorize("GET", "/api/v1/carrito/activo").type())
                .isEqualTo(RbacPolicy.Type.AUTHENTICATED);
        assertThat(policy.authorize("POST", "/api/v1/pedidos/generar").type())
                .isEqualTo(RbacPolicy.Type.AUTHENTICATED);
        assertThat(policy.authorize("POST", "/api/v1/pagos/iniciar").type())
                .isEqualTo(RbacPolicy.Type.AUTHENTICATED);
    }

    @Test
    @DisplayName("el formulario de contacto es público en POST; la bandeja es solo STAFF")
    void contactoPublico() {
        assertThat(policy.authorize("POST", "/api/v1/contacto/mensajes").type()).isEqualTo(RbacPolicy.Type.PUBLIC);
        var lectura = policy.authorize("GET", "/api/v1/contacto/mensajes");
        assertThat(lectura.type()).isEqualTo(RbacPolicy.Type.ROLES);
        assertThat(lectura.roles()).contains("ROLE_VENDEDOR", "ROLE_ADMIN", "ROLE_SUPER_ADMIN");
        assertThat(lectura.roles()).doesNotContain("ROLE_CLIENTE");
    }

    @Test
    @DisplayName("una ruta desconocida bajo /api requiere autenticación por defecto")
    void rutaDesconocidaAutenticado() {
        assertThat(policy.authorize("GET", "/api/v1/desconocido").type())
                .isEqualTo(RbacPolicy.Type.AUTHENTICATED);
    }

    @Test
    @DisplayName("listar TODOS los pedidos/pagos es solo STAFF (no clientes)")
    void listarTodosSoloStaff() {
        for (String path : new String[]{"/api/v1/pedidos", "/api/v1/pagos"}) {
            var decision = policy.authorize("GET", path);
            assertThat(decision.type()).isEqualTo(RbacPolicy.Type.ROLES);
            assertThat(decision.roles()).contains("ROLE_VENDEDOR", "ROLE_ADMIN", "ROLE_SUPER_ADMIN");
            assertThat(decision.roles()).doesNotContain("ROLE_CLIENTE");
        }
        // el cliente ve sus PROPios pedidos vía /pedidos/cliente
        assertThat(policy.authorize("GET", "/api/v1/pedidos/cliente").type())
                .isEqualTo(RbacPolicy.Type.AUTHENTICATED);
    }

    @Test
    @DisplayName("operaciones sensibles de auth exigen ROLE_SUPER_ADMIN")
    void authSensibleSoloSuperAdmin() {
        assertThat(policy.authorize("DELETE", "/api/v1/auth/inhabilitar").roles()).containsExactly("ROLE_SUPER_ADMIN");
        assertThat(policy.authorize("POST", "/api/v1/auth/credencial").roles()).containsExactly("ROLE_SUPER_ADMIN");
        assertThat(policy.authorize("GET", "/api/v1/auth/revocado/x").roles()).containsExactly("ROLE_SUPER_ADMIN");
    }
}