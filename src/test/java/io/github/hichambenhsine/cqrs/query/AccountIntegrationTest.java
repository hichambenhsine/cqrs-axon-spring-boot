package io.github.hichambenhsine.cqrs.query;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.hichambenhsine.cqrs.AxonTestConfig;
import io.github.hichambenhsine.cqrs.command.dto.AddAccountRequestDTO;
import io.github.hichambenhsine.cqrs.command.dto.CreditAccountRequestDTO;
import io.github.hichambenhsine.cqrs.command.dto.DebitAccountRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AxonTestConfig.class)
class AccountIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void endToEndAccountFlow() throws Exception {
        // Create account
        AddAccountRequestDTO createRequest = new AddAccountRequestDTO(1000.0, "MAD");
        MvcResult createResult = mockMvc.perform(post("/commands/account/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(request().asyncStarted())
                .andReturn();

        MvcResult createDispatched = mockMvc.perform(asyncDispatch(createResult)).andReturn();
        int createStatus = createDispatched.getResponse().getStatus();
        String createBody = createDispatched.getResponse().getContentAsString();
        if (createStatus != 201) {
            throw new AssertionError("Create failed with status " + createStatus + " body=" + createBody);
        }
        String accountId = createBody.replace("\"", "").trim();

        assertNotNull(accountId);
        assertFalse(accountId.isBlank());

        // Credit account
        CreditAccountRequestDTO creditRequest = new CreditAccountRequestDTO(accountId, 200.0, "MAD");
        MvcResult creditResult = mockMvc.perform(put("/commands/account/credit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(creditRequest)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(creditResult))
                .andExpect(status().isAccepted());

        // Debit account
        DebitAccountRequestDTO debitRequest = new DebitAccountRequestDTO(accountId, 150.0, "MAD");
        MvcResult debitResult = mockMvc.perform(put("/commands/account/debit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(debitRequest)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(debitResult))
                .andExpect(status().isAccepted());

        // Query all accounts
        MvcResult allResult = mockMvc.perform(get("/query/account/all"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(allResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$[?(@.id == '" + accountId + "')].currency").value(hasSize(1)))
                .andExpect(jsonPath("$[?(@.id == '" + accountId + "')].status").value(hasSize(1)));

        // Query statement
        MvcResult statementResult = mockMvc.perform(get("/query/account/statement/{accountId}", accountId))
                .andExpect(request().asyncStarted())
                .andReturn();

        MvcResult statementMvcResult = mockMvc.perform(asyncDispatch(statementResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.account.id", is(accountId)))
                .andExpect(jsonPath("$.account.balance", is(1050.0)))
                .andExpect(jsonPath("$.account.currency", is("MAD")))
                .andExpect(jsonPath("$.account.status", is("ACTIVATED")))
                .andExpect(jsonPath("$.operations.length()", is(2)))
                .andReturn();

        JsonNode statement = objectMapper.readTree(statementMvcResult.getResponse().getContentAsString());
        assertEquals("DEBIT", statement.get("operations").get(0).get("type").asText());
        assertEquals("CREDIT", statement.get("operations").get(1).get("type").asText());

        // Query event store
        MvcResult eventsResult = mockMvc.perform(get("/commands/account/events/{accountId}", accountId))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode events = objectMapper.readTree(eventsResult.getResponse().getContentAsString());
        assertTrue(events.isArray());
        assertEquals(4, events.size());
        assertEquals("AccountCreatedEvent", events.get(0).get("type").asText());
        assertEquals("AccountActivatedEvent", events.get(1).get("type").asText());
        assertEquals("AccountCreditedEvent", events.get(2).get("type").asText());
        assertEquals("AccountDebitedEvent", events.get(3).get("type").asText());
        assertEquals(accountId, events.get(0).get("payload").get("id").asText());
    }

    @Test
    void createAccountWithInvalidBalanceReturnsBadRequest() throws Exception {
        AddAccountRequestDTO invalidRequest = new AddAccountRequestDTO(-10.0, "MAD");
        MvcResult result = mockMvc.perform(post("/commands/account/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.message").exists());
    }
}
