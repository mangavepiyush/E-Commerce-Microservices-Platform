package com.piyushmangave.backendproject.models;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Entity
@Getter
@Setter
public class Subcategory extends BaseModel implements Serializable {

    private String surname;
}
