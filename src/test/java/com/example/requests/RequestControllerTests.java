package com.example.requests;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
class RequestControllerTests {

    @Test
    void returns404WhenApplicationDoesNotExist() throws Exception {
        ApplicationService service = mock(ApplicationService.class);
        when(service.findOdooId(5003L)).thenReturn(null);

        var mockMvc = MockMvcBuilders
                .standaloneSetup(new RequestController(service))
                .build();

        mockMvc.perform(get("/applications/5003"))
                .andExpect(status().isNotFound());
    }




    @Test
void returns200AndOdooIdWhenApplicationExists() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    when(service.findOdooId(9901L)).thenReturn(5001L);

    var mockMvc = MockMvcBuilders
            .standaloneSetup(new RequestController(service))
            .build();

    mockMvc.perform(get("/applications/9901"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.odooId").value(5001));
}
@Test
void returnsExistingOdooIdWhenApplicationAlreadyExists() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    when(service.sync(1993L))
            .thenReturn(new ApplicationService.SyncResult(1993L, 5001L, false));

    var mockMvc = MockMvcBuilders
            .standaloneSetup(new RequestController(service))
            .build();

    mockMvc.perform(post("/applications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"apiId\": 1993}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.odooId").value(5001))
            .andExpect(jsonPath("$.created").value(false));
}


@Test
void returns201WhenApplicationIsCreated() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    when(service.sync(1985L))
            .thenReturn(new ApplicationService.SyncResult(1985L, 7L, true));

    var mockMvc = MockMvcBuilders
            .standaloneSetup(new RequestController(service))
            .build();

    mockMvc.perform(post("/applications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"apiId\": 1985}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.odooId").value(7))
            .andExpect(jsonPath("$.created").value(true));
}



@Test
void returns403WhenWriteKeyIsMissing() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    var controller = new RequestController(service);
    ReflectionTestUtils.setField(controller, "writeKey", "test-only-key");

    var mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

    mockMvc.perform(put("/applications/9901")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"odooId\": 5001}"))
            .andExpect(status().isForbidden());

    verifyNoInteractions(service);
}


@Test
void updatesApplicationWhenWriteKeyIsValid() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    when(service.updateOdooId(9901L, 5001L)).thenReturn(5001L);

    var controller = new RequestController(service);
    ReflectionTestUtils.setField(controller, "writeKey", "test-only-key");

    var mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

    mockMvc.perform(put("/applications/9901")
                    .header("X-Write-Key", "test-only-key")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"odooId\": 5001}"))
                      .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.apiId").value(9901))
            .andExpect(jsonPath("$.odooId").value(5001))
            .andExpect(jsonPath("$.created").value(false));

    verify(service).updateOdooId(9901L, 5001L);
}

@Test
void returns204WhenApplicationIsDeleted() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    when(service.deleteByApiId(9901L)).thenReturn(1);

    var controller = new RequestController(service);
    ReflectionTestUtils.setField(controller, "writeKey", "test-only-key");

    var mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

    mockMvc.perform(delete("/applications/9901")
                    .header("X-Write-Key", "test-only-key"))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

    verify(service).deleteByApiId(9901L);
}

@Test
void returns404WhenApplicationToDeleteDoesNotExist() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    when(service.deleteByApiId(5003L)).thenReturn(0);

    var controller = new RequestController(service);
    ReflectionTestUtils.setField(controller, "writeKey", "test-only-key");

    var mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

    mockMvc.perform(delete("/applications/5003")
                    .header("X-Write-Key", "test-only-key"))
            .andExpect(status().isNotFound());

    verify(service).deleteByApiId(5003L);
}
@Test
void returns403WhenDeleteWriteKeyIsMissing() throws Exception {
    ApplicationService service = mock(ApplicationService.class);
    var controller = new RequestController(service);
    ReflectionTestUtils.setField(controller, "writeKey", "test-only-key");

    var mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

    mockMvc.perform(delete("/applications/9901"))
            .andExpect(status().isForbidden());

    verifyNoInteractions(service);
}
}