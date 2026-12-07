package ma.enset.poc.beneficiary.rest;

import ma.enset.poc.beneficiary.PersonType;

public class BeneficiaryDto {
    private String id;
    private String firstName;
    private String lastName;
    private String rib;
    private PersonType personType;

    public BeneficiaryDto() {
    }

    public BeneficiaryDto(String id, String firstName, String lastName, String rib, PersonType personType) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.rib = rib;
        this.personType = personType;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getRib() {
        return rib;
    }

    public void setRib(String rib) {
        this.rib = rib;
    }

    public PersonType getPersonType() {
        return personType;
    }

    public void setPersonType(PersonType personType) {
        this.personType = personType;
    }
}