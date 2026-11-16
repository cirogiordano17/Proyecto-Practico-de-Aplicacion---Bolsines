package com.utn.bolsines.modelo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Usuario del sistema ({@code <<Entity>> Usuario} del diagrama del RCU36).
 *
 * <p>Atributos del diagrama: {@code nombre} y {@code password}. El atributo
 * {@code password} guarda el <strong>hash</strong> de la contraseña, nunca el
 * texto plano: el hashing lo aplica el servicio correspondiente antes de
 * persistir (NRF-006).</p>
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "password")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    /** Hash de la contraseña: no se serializa ni se escribe en el registro. */
    @JsonIgnore
    @Column(name = "password_hash", nullable = false)
    private String password;

    /** {@code new()}: la creación de un usuario es su constructor. */
    public Usuario(String nombre, String password) {
        this.nombre = nombre;
        this.password = password;
    }
}
