package com.atelie.ecommerce.application.dto.order;



/**
 * DTO para resposta de geração de etiqueta de logística reversa. Substitui o
 * uso de Map genérico para garantir um contrato de API profissional e tipado.
 */
public class OrderReverseLabelResponse {
	private String trackingCode;
	private String status;
	private String message;
	private String labelUrl;
	private boolean error;

    public OrderReverseLabelResponse() {}

    public String getTrackingCode() { return trackingCode; }
    public void setTrackingCode(String trackingCode) { this.trackingCode = trackingCode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getLabelUrl() { return labelUrl; }
    public void setLabelUrl(String labelUrl) { this.labelUrl = labelUrl; }
    public boolean isError() { return error; }
    public void setError(boolean error) { this.error = error; }

    public static OrderReverseLabelResponseBuilder builder() { return new OrderReverseLabelResponseBuilder(); }

    public static class OrderReverseLabelResponseBuilder {
        private String trackingCode; private String status; private String message; private String labelUrl; private boolean error;

        public OrderReverseLabelResponseBuilder trackingCode(String trackingCode) { this.trackingCode = trackingCode; return this; }
        public OrderReverseLabelResponseBuilder status(String status) { this.status = status; return this; }
        public OrderReverseLabelResponseBuilder message(String message) { this.message = message; return this; }
        public OrderReverseLabelResponseBuilder labelUrl(String labelUrl) { this.labelUrl = labelUrl; return this; }
        public OrderReverseLabelResponseBuilder error(boolean error) { this.error = error; return this; }

        public OrderReverseLabelResponse build() {
            OrderReverseLabelResponse response = new OrderReverseLabelResponse();
            response.setTrackingCode(trackingCode);
            response.setStatus(status);
            response.setMessage(message);
            response.setLabelUrl(labelUrl);
            response.setError(error);
            return response;
        }
    }

	public static OrderReverseLabelResponse success(String trackingCode, String labelUrl) {
		return OrderReverseLabelResponse.builder().trackingCode(trackingCode).labelUrl(labelUrl).status("CREATED")
				.error(false).build();
	}

	public static OrderReverseLabelResponse failure(String message) {
		return OrderReverseLabelResponse.builder().message(message).status("ERROR").error(true).build();
	}
}
