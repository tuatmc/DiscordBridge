"""The error of a failed step."""


class Failed(Exception):
    """The message says what is wrong."""


def require(condition, problem):
    """Stop the step if the condition is false."""
    if not condition:
        raise Failed(problem)
