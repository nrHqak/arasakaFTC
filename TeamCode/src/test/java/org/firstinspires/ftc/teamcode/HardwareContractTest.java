package org.firstinspires.ftc.teamcode;

import static org.junit.Assert.assertThrows;

import java.lang.reflect.Proxy;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorController;

import org.firstinspires.ftc.teamcode.hardware.FtcHardware.Ports;
import org.junit.Test;

public class HardwareContractTest {
    @Test public void duplicatePhysicalMotorPortIsRejectedEvenWithDifferentNames() {
        DcMotorController controller = (DcMotorController) Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{DcMotorController.class},
                (proxy, method, args) -> { throw new UnsupportedOperationException(method.getName()); });
        Ports registry = new Ports();
        registry.claim(motor(controller, 0), "drive");
        registry.claim(motor(controller, 1), "independent");
        assertThrows(IllegalArgumentException.class, () -> registry.claim(motor(controller, 0), "alias"));
    }

    private DcMotor motor(DcMotorController controller, int port) {
        return (DcMotor) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{DcMotor.class},
                (proxy, method, args) -> {
                    if ("getController".equals(method.getName())) return controller;
                    if ("getPortNumber".equals(method.getName())) return port;
                    throw new UnsupportedOperationException(method.getName());
                });
    }
}
