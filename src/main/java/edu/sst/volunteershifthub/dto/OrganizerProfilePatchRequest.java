package edu.sst.volunteershifthub.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * An omitted field stays null here and keeps its current value. An explicit JSON null is rejected while parsing.
 * This is a class and not a record because Jackson calls a setter only for a field that was sent, while a record
 * cannot tell an omitted field from a null one.
 */
public class OrganizerProfilePatchRequest {

    @Size(min = 2, max = 100)
    private String name;

    @Email
    @Size(min = 1, max = 254)
    private String email;

    @Size(min = 5, max = 1000)
    private String description;

    @Size(max = 10)
    private List<@NotBlank @Size(max = 40) String> tags;

    public String getName() {
        return name;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setName(String name) {
        this.name = Trim.text(name);
    }

    public String getEmail() {
        return email;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setEmail(String email) {
        this.email = email;
    }

    public String getDescription() {
        return description;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setDescription(String description) {
        this.description = Trim.text(description);
    }

    public List<String> getTags() {
        return tags;
    }

    @JsonSetter(nulls = Nulls.FAIL)
    public void setTags(List<String> tags) {
        this.tags = Trim.all(tags);
    }
}
