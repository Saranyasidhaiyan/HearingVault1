"""Custom JSON exception handler for consistent API error responses."""
from rest_framework.views import exception_handler


def api_exception_handler(exc, context):
    response = exception_handler(exc, context)
    if response is None:
        return None

    data = response.data
    if isinstance(data, dict) and "detail" in data and len(data) == 1:
        message = str(data["detail"])
        errors = None
    elif isinstance(data, dict):
        first_key = next(iter(data))
        first_val = data[first_key]
        if isinstance(first_val, list) and first_val:
            message = f"{first_key}: {first_val[0]}"
        else:
            message = f"{first_key}: {first_val}"
        errors = data
    elif isinstance(data, list) and data:
        message = str(data[0])
        errors = data
    else:
        message = str(data)
        errors = None

    payload = {
        "status_code": response.status_code,
        "message": message,
    }
    if errors is not None:
        payload["errors"] = errors
    response.data = payload
    return response
