package com.vn9melody.openerp.core.publicapi;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Public fill page (DES-ARCH-S22-001 §3.2 item 3): a minimal no-auth HTML
 * bootstrap that mints a PUBLIC_SURFACE session via
 * {@code POST /api/v1/public/session/form} and mounts the same-origin static
 * {@code op-form-fill} component from {@code /modules/form/main.js}. The page
 * contains no data and never puts the token in the URL.
 */
@Path("/public/forms")
public class PublicFormPageResource {

    @GET
    @Path("/{tenantSlug}/{formSlug}")
    @Produces(MediaType.TEXT_HTML)
    public String page(@PathParam("tenantSlug") String tenantSlug,
                       @PathParam("formSlug") String formSlug) {
        String safeTenant = tenantSlug.replaceAll("[^a-z0-9-]", "");
        String safeForm = formSlug.replaceAll("[^a-z0-9_-]", "");
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                  <meta charset="utf-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1" />
                  <meta name="color-scheme" content="light" />
                  <title>Form</title>
                  <style>
                    :root { color-scheme: light; }
                    html, body {
                      margin: 0;
                      background: #f5f5f4;
                      color: #1c1917;
                      font-family: system-ui, sans-serif;
                      font-size: 14px;
                    }
                    #fill { max-width: 720px; margin: 0 auto; padding: 16px; }
                    #status { padding: 48px 16px; text-align: center; color: #44403c; font-size: 14px; }
                  </style>
                </head>
                <body>
                  <div id="fill"><div id="status">Loading form...</div></div>
                  <script type="module">
                    const tenantSlug = '%TENANT%';
                    const formSlug = '%FORM%';
                    const status = document.getElementById('status');
                    try {
                      const sessionResponse = await fetch('/api/v1/public/session/form', {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ tenant_slug: tenantSlug, form_slug: formSlug })
                      });
                      const sessionBody = await sessionResponse.json();
                      if (!sessionResponse.ok || !sessionBody.success) {
                        throw new Error(sessionBody.code || 'SESSION_FAILED');
                      }
                      const token = sessionBody.data.token;
                      if (!document.querySelector('link[data-op-public-form-style]')) {
                        const link = document.createElement('link');
                        link.rel = 'stylesheet';
                        link.href = '/modules/form/styles.css';
                        link.setAttribute('data-op-public-form-style', '');
                        document.head.appendChild(link);
                      }
                      const script = document.createElement('script');
                      script.type = 'module';
                      script.src = '/modules/form/main.js';
                      script.onload = async () => {
                        try {
                          await customElements.whenDefined('op-form-fill');
                          const host = document.getElementById('fill');
                          host.innerHTML = '';
                          const element = document.createElement('op-form-fill');
                          element.id = 'public-form-element';
                          element.setAttribute('form-slug', formSlug);
                          element.setAttribute('tenant-slug', tenantSlug);
                          element.setAttribute('public-token', token);
                          element.publicToken = token;
                          host.appendChild(element);
                        } catch (error) {
                          status.textContent = 'Form is unavailable.';
                        }
                      };
                      script.onerror = () => { status.textContent = 'Form is unavailable.'; };
                      document.head.appendChild(script);
                    } catch (error) {
                      status.textContent = error.message === 'PUBLIC_RATE_LIMITED'
                        ? 'Too many requests. Please retry later.'
                        : 'This form is not available.';
                    }
                  </script>
                </body>
                </html>
                """
                .replace("%TENANT%", safeTenant)
                .replace("%FORM%", safeForm);
    }
}
