package cl.nutrivida.backend_nutrivida.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Fila compartida por todas las instancias para serializar cambios de agenda en Oracle. */
@Entity
@Table(name = "AGENDA_BLOQUEO")
public class AgendaBloqueo {
    @Id
    @Column(name = "ID_BLOQUEO")
    private Long id;
}
