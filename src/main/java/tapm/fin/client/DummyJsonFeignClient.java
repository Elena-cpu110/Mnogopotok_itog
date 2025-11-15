package tapm.fin.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tapm.fin.client.dto.DummyJsonProductResponse;

@FeignClient(name = "dummyJsonClient", url = "${collector.dummy-json.base-url:https://dummyjson.com}")
public interface DummyJsonFeignClient {
    @GetMapping("/products/{id}")
    DummyJsonProductResponse fetchProduct(@PathVariable("id") long id);
}

