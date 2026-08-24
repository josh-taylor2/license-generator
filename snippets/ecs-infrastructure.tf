# PORTFOLIO SNIPPET: ECS Fargate deployment infrastructure for the License Generator
#
# Demonstrates:
# - ECS Fargate task definition with health checks
# - Internal ALB with HTTPS (TLS 1.3)
# - Container environment injection from SSM Parameter Store
# - Network configuration (private subnets, security groups)
# - Full deployment pipeline: build → push to registry → Terraform apply

# --- ECS Task Definition (Fargate) ---
resource "aws_ecs_task_definition" "app" {
  family                   = "license-generator"
  execution_role_arn       = aws_iam_role.ecs_task_execution.arn
  task_role_arn            = aws_iam_role.ecs_task_execution.arn
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.container_cpu
  memory                   = var.container_memory

  runtime_platform {
    cpu_architecture        = "X86_64"
    operating_system_family = "LINUX"
  }

  container_definitions = jsonencode([{
    name      = "license-generator"
    image     = var.container_image
    cpu       = tonumber(var.container_cpu)
    memory    = tonumber(var.container_memory)
    essential = true

    healthCheck = {
      command      = ["CMD-SHELL", "curl -f http://localhost:8080/health || exit 1"]
      interval     = 30
      retries      = 10
      startPeriod  = 60
      timeout      = 20
    }

    portMappings = [{
      containerPort = 8080
      hostPort      = 8080
      protocol      = "tcp"
    }]

    environment = [
      { name = "SPRING_PROFILES_ACTIVE", value = var.environment },
      { name = "MONGO_DB_HOST_NAME",     value = var.mongo_host },
      { name = "MONGO_DB_PORT",          value = var.mongo_port },
      { name = "OKTA_CLIENT_ID",         value = data.aws_ssm_parameter.oidc_client_id.value },
      { name = "OKTA_CLIENT_SECRET",     value = data.aws_ssm_parameter.oidc_client_secret.value },
      { name = "REDIRECT_URI",           value = var.redirect_uri }
    ]

    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-create-group  = "true"
        awslogs-group         = "/ecs/license-generator"
        awslogs-region        = var.region
        awslogs-stream-prefix = "ecs"
      }
    }
  }])
}

# --- ECS Service ---
resource "aws_ecs_service" "app" {
  name            = "license-generator"
  cluster         = aws_ecs_cluster.app.id
  task_definition = aws_ecs_task_definition.app.arn
  desired_count   = 1
  launch_type     = "FARGATE"

  network_configuration {
    subnets         = [data.aws_subnet.private_1.id, data.aws_subnet.private_2.id]
    security_groups = [aws_security_group.app.id]
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.app.arn
    container_name   = "license-generator"
    container_port   = 8080
  }
}

# --- Internal ALB (HTTPS only) ---
resource "aws_lb" "app" {
  name               = "license-generator"
  internal           = true
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = [data.aws_subnet.private_1.id, data.aws_subnet.private_2.id]
}

resource "aws_alb_listener" "https" {
  load_balancer_arn = aws_lb.app.arn
  port              = 443
  protocol          = "HTTPS"
  ssl_policy        = "ELBSecurityPolicy-TLS13-1-2-2021-06"
  certificate_arn   = data.aws_acm_certificate.domain.arn

  default_action {
    target_group_arn = aws_lb_target_group.app.arn
    type             = "forward"
  }
}
