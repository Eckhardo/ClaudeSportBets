package org.ebi.sportbets.controller;

import org.ebi.sportbets.service.TippTableService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@WebMvcTest(TippTableController.class)
class TippTableControllerTest {

    @Autowired
    private MockMvcTester mockMvc;

    @MockitoBean
    private TippTableService tippTableService;

    @ParameterizedTest
    @ValueSource(strings = {"compId", "commId", "startSpieltag", "stopSpieltag"})
    void should_returnBadRequest_when_requiredParameterIsMissing(String missing) {
        // Arrange
        Map<String, String> params = new HashMap<>(Map.of(
                "compId", "3", "commId", "7", "startSpieltag", "1", "stopSpieltag", "2"));
        params.remove(missing);
        MultiValueMap<String, String> query = new LinkedMultiValueMap<>();
        params.forEach(query::add);

        // Act
        MvcTestResult result = mockMvc.get().uri("/v1/tippTable").params(query).exchange();

        // Assert
        assertThat(result).hasStatus(400)
                .bodyJson()
                .extractingPath("$.fieldErrors[*].field").asArray().containsExactly(missing);
    }
}
