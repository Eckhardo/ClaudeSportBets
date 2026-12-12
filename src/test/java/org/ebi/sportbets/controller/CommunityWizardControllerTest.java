package org.ebi.sportbets.controller;

import org.ebi.sportbets.dto.CommunityWizardRecord;
import org.ebi.sportbets.dto.CommunityWizardTippModusRecord;
import org.ebi.sportbets.dto.CompetitionMembershipDto;
import org.ebi.sportbets.exception.BusinessRuleException;
import org.ebi.sportbets.exception.DuplicateResourceException;
import org.ebi.sportbets.exception.ResourceNotFoundException;
import org.ebi.sportbets.service.CommunityWizardService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@WebMvcTest(CommunityWizardController.class)
class CommunityWizardControllerTest {

    private static final String URI = "/v1/commWizard";

    private static final String VALID_REQUEST = """
            {
              "commName": "  Kickers  ",
              "commDescription": "Office betting group",
              "compId": 4,
              "compName": "Bundesliga 2026",
              "tipperUserName": "admin",
              "tipperIds": [10, 11],
              "tippModi": [
                {"name": "Points", "type": "PointTipp", "deadline": 15, "totalPoints": 10}
              ]
            }
            """;

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private CommunityWizardService wizardService;

    private MvcTestResult postWizard(String body) {
        return mvc.post().uri(URI)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    @Test
    void should_return201WithBody_when_postWithValidRequest() {
        // Arrange
        given(wizardService.save(any(CommunityWizardRecord.class))).willReturn(CompetitionMembershipDto.builder()
                .id(7L)
                .communityId(2L)
                .competitionId(4L)
                .build());

        // Act
        MvcTestResult result = postWizard(VALID_REQUEST);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"id": 7, "communityId": 2, "competitionId": 4}
                        """);
    }

    @Test
    void should_passDeserializedRecordToService_when_postWithValidRequest() {
        // Arrange
        given(wizardService.save(any(CommunityWizardRecord.class)))
                .willReturn(CompetitionMembershipDto.builder().id(7L).communityId(2L).competitionId(4L).build());
        ArgumentCaptor<CommunityWizardRecord> captor = ArgumentCaptor.forClass(CommunityWizardRecord.class);

        // Act
        postWizard(VALID_REQUEST);

        // Assert
        then(wizardService).should().save(captor.capture());
        assertThat(captor.getValue()).isEqualTo(CommunityWizardRecord.builder()
                .commName("Kickers")
                .commDescription("Office betting group")
                .compId(4L)
                .compName("Bundesliga 2026")
                .tipperUserName("admin")
                .tipperIds(List.of(10L, 11L))
                .tippModi(List.of(CommunityWizardTippModusRecord.builder()
                        .name("Points")
                        .type("PointTipp")
                        .deadline(15)
                        .totalPoints(10)
                        .build()))
                .build());
    }

    @Test
    void should_return400WithAllFieldErrors_when_postWithEmptyRequest() {
        // Arrange
        String invalidRequest = "{}";

        // Act
        MvcTestResult result = postWizard(invalidRequest);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.fieldErrors[*].field")
                .asArray()
                .containsExactlyInAnyOrder(
                        "commName", "commDescription", "compId", "compName",
                        "tipperUserName", "tipperIds", "tippModi");
    }

    @Test
    void should_return400_when_postWithTooShortCommunityName() {
        // Arrange
        String invalidRequest = VALID_REQUEST.replace("\"  Kickers  \"", "\"Kick\"");

        // Act
        MvcTestResult result = postWizard(invalidRequest);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.fieldErrors[*].field")
                .asArray()
                .containsExactly("commName");
    }

    @Test
    void should_return400WithNestedFieldErrors_when_postWithInvalidTippModus() {
        // Arrange
        String invalidRequest = VALID_REQUEST.replace(
                "{\"name\": \"Points\", \"type\": \"PointTipp\", \"deadline\": 15, \"totalPoints\": 10}",
                "{\"deadline\": -5}");

        // Act
        MvcTestResult result = postWizard(invalidRequest);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.fieldErrors[*].field")
                .asArray()
                .containsExactlyInAnyOrder("tippModi[0].name", "tippModi[0].type", "tippModi[0].deadline");
    }

    @Test
    void should_notCallService_when_postWithInvalidRequest() {
        // Arrange
        String invalidRequest = "{}";

        // Act
        postWizard(invalidRequest);

        // Assert
        then(wizardService).should(never()).save(any());
    }

    @Test
    void should_return400_when_postWithMalformedJson() {
        // Arrange
        String malformedRequest = "{\"commName\": ";

        // Act
        MvcTestResult result = postWizard(malformedRequest);

        // Assert
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void should_return404_when_postWithUnknownCompetition() {
        // Arrange
        given(wizardService.save(any(CommunityWizardRecord.class)))
                .willThrow(new ResourceNotFoundException("Competition", 4L));

        // Act
        MvcTestResult result = postWizard(VALID_REQUEST);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.message")
                .isEqualTo("Competition with id 4 not found");
    }

    @Test
    void should_return409_when_postWithExistingCommunityName() {
        // Arrange
        given(wizardService.save(any(CommunityWizardRecord.class)))
                .willThrow(new DuplicateResourceException("Community already exists with name: Kickers"));

        // Act
        MvcTestResult result = postWizard(VALID_REQUEST);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.message")
                .isEqualTo("Community already exists with name: Kickers");
    }

    @Test
    void should_return422_when_postWithUnknownTippModusType() {
        // Arrange
        given(wizardService.save(any(CommunityWizardRecord.class)))
                .willThrow(new BusinessRuleException("Unknown tippModus type FooTipp"));

        // Act
        MvcTestResult result = postWizard(VALID_REQUEST);

        // Assert
        assertThat(result)
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .bodyJson()
                .extractingPath("$.message")
                .isEqualTo("Unknown tippModus type FooTipp");
    }
}
