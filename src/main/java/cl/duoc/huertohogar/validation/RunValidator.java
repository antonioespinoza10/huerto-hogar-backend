package cl.duoc.huertohogar.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Algoritmo módulo 11: se multiplican los dígitos del cuerpo, de derecha a izquierda, por 2, 3, 4, 5, 6, 7, 2, 3...
 * El dígito verificador es 11 - (suma % 11); 11 se escribe 0 y 10 se escribe K.
 */
public class RunValidator implements ConstraintValidator<RunValido, String> {

    @Override
    public boolean isValid(String run, ConstraintValidatorContext context) {
        return run == null || run.isBlank() || esValido(run); // vacío lo controla @NotBlank
    }

    public static boolean esValido(String run) {
        if (run == null) return false;
        String valor = run.trim().toUpperCase();
        if (!valor.matches("^\\d{6,8}[0-9K]$")) return false; // largo total entre 7 y 9
        String cuerpo = valor.substring(0, valor.length() - 1);
        char dv = valor.charAt(valor.length() - 1);
        return dv == digitoVerificador(cuerpo);
    }

    public static char digitoVerificador(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        return resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
    }
}
