package com.ptudpm.ordersaga.order.api;

public final class OrderExamplePayloads {

    private OrderExamplePayloads() {
    }

    public static final String SUCCESS = """
            {
              "customerId": "CUS-001",
              "items": [
                {
                  "productCode": "SKU-IPHONE-15",
                  "quantity": 1,
                  "unitPrice": 19990000
                },
                {
                  "productCode": "SKU-AIRPODS-PRO",
                  "quantity": 1,
                  "unitPrice": 5990000
                }
              ],
              "payment": {
                "method": "CREDIT_CARD",
                "sourceRef": "tok_visa_123"
              }
            }
            """;

    public static final String FAILURE = """
            {
              "customerId": "CUS-002",
              "items": [
                {
                  "productCode": "SKU-IPAD-AIR",
                  "quantity": 1,
                  "unitPrice": 16990000
                }
              ],
              "payment": {
                "method": "CREDIT_CARD",
                "sourceRef": "FAIL_demo_card"
              }
            }
            """;
}
