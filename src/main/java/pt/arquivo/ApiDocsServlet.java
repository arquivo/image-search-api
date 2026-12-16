package pt.arquivo;

import com.google.gson.GsonBuilder;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Serves the OpenAPI 3 description of this API under /imagesearch/api-docs/v3, for the central Swagger UI at
 * arquivo.pt/api-docs to browse. The search is a plain servlet rather than Spring MVC controllers, so there's nothing
 * to generate the description from: it's written by hand in api-docs/openapi.yaml.
 */
public class ApiDocsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    static final String SPEC_RESOURCE = "api-docs/openapi.yaml";

    private byte[] specJson;

    @Override
    public void init() throws ServletException {
        specJson = loadSpecJson();
    }

    // YAML is easier to write and review than JSON, but clients expect JSON, so convert it once at startup.
    static byte[] loadSpecJson() throws ServletException {
        try (InputStream in = ApiDocsServlet.class.getClassLoader().getResourceAsStream(SPEC_RESOURCE)) {
            if (in == null) {
                throw new IOException(SPEC_RESOURCE + " not found");
            }
            Object spec = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
            return new GsonBuilder().disableHtmlEscaping().create().toJson(spec).getBytes(StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            throw new ServletException("Can't load " + SPEC_RESOURCE, e);
        }
    }

    // Mapped to the whole /imagesearch/api-docs/* subtree so nothing else under it falls through to the search servlet
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!"/v3".equals(request.getPathInfo())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getOutputStream().write(specJson);
    }
}
