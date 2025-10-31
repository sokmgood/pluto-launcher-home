
#ifndef DEVICEMANAGER_GPIO_HANDLE_H
#define DEVICEMANAGER_GPIO_HANDLE_H

#include <jni.h>

#define SUNXI_PA_BASE	0
#define SUNXI_PB_BASE	32
#define SUNXI_PC_BASE	64
#define SUNXI_PD_BASE	96
#define SUNXI_PE_BASE	128
#define SUNXI_PF_BASE	160
#define SUNXI_PG_BASE	192
#define SUNXI_PH_BASE	224
#define SUNXI_PI_BASE	256
#define SUNXI_PJ_BASE	288
#define SUNXI_PK_BASE	320
#define SUNXI_PL_BASE	352
#define SUNXI_PM_BASE	384
#define SUNXI_PN_BASE	416
#define SUNXI_PO_BASE	448

/* sunxi gpio name space */
#define GPIOA(n)	(SUNXI_PA_BASE + (n))
#define GPIOB(n)	(SUNXI_PB_BASE + (n))
#define GPIOC(n)	(SUNXI_PC_BASE + (n))
#define GPIOD(n)	(SUNXI_PD_BASE + (n))
#define GPIOE(n)	(SUNXI_PE_BASE + (n))
#define GPIOF(n)	(SUNXI_PF_BASE + (n))
#define GPIOG(n)	(SUNXI_PG_BASE + (n))
#define GPIOH(n)	(SUNXI_PH_BASE + (n))
#define GPIOI(n)	(SUNXI_PI_BASE + (n))
#define GPIOJ(n)	(SUNXI_PJ_BASE + (n))
#define GPIOK(n)	(SUNXI_PK_BASE + (n))
#define GPIOL(n)	(SUNXI_PL_BASE + (n))
#define GPIOM(n)	(SUNXI_PM_BASE + (n))
#define GPION(n)	(SUNXI_PN_BASE + (n))
#define GPIOO(n)	(SUNXI_PO_BASE + (n))

#define GPIO_DIR_OUTPUT     0
#define GPIO_DIR_INPUT      1

#define GPIO_LOW            0
#define GPIO_HIGH           1

#ifdef __cplusplus
#define EXTERNC extern "C"
#else
#define EXTERNC
#endif

typedef void (*STATUS_CALLBACK_FNC)(JNIEnv* env, const char* value);

EXTERNC bool is_port_valid(int port);
EXTERNC int parse_gpio_name(const char* gpio);
EXTERNC int write_gpio(int gpio, int value);
EXTERNC int read_gpio(int gpio);
EXTERNC int write_gpio_direction(int gpio, int direction);
EXTERNC bool gpio_export(int gpio);
EXTERNC bool gpio_unexport(int gpio);

EXTERNC void gpio_start_watching();
EXTERNC void gpio_stop_watching();
EXTERNC int get_infrared_value();

#endif //DEVICEMANAGER_GPIO_HANDLE_H

